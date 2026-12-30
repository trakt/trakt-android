package tv.trakt.trakt.core.people.follow.usecases

import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.data.local.FollowedPeopleLocalSource
import tv.trakt.trakt.common.data.remote.PeopleFollowRemoteSource
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_TRAKT_VIP_LIMIT
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.FollowedPerson

internal class FollowPersonUseCase(
    private val localSource: FollowedPeopleLocalSource,
    private val remoteSource: PeopleFollowRemoteSource,
    private val analytics: Analytics,
) {
    private val mutex = Mutex()
    private val latestChanges = mutableMapOf<ChangeKey, Change>()
    private val confirmedFollows = mutableMapOf<ChangeKey, Boolean>()
    private val pendingFollows = MutableStateFlow<Map<TraktId, Boolean>>(emptyMap())

    /**
     * A person whose change is still being sent keeps the state from before the tap.
     */
    fun observeFollowedIds(): Flow<ImmutableSet<TraktId>> {
        return combine(localSource.people, pendingFollows) { people, pending ->
            val settledIds = people.orEmpty().map { it.id }.filter { it !in pending }
            (settledIds + pending.filterValues { it }.keys).toImmutableSet()
        }.distinctUntilChanged()
    }

    fun observePendingIds(): Flow<ImmutableSet<TraktId>> {
        return pendingFollows
            .map { it.keys.toImmutableSet() }
            .distinctUntilChanged()
    }

    fun isPending(personId: TraktId): Boolean {
        return personId in pendingFollows.value
    }

    /**
     * Shows the change at once and sends it after earlier ones, even when the screen closes.
     * A tap that was reversed while it waited is not sent. A failed one goes back to the last state
     * the server confirmed, unless a later tap replaced it.
     * After signing out, waiting taps are neither sent nor undone.
     */
    suspend fun setFollowed(
        person: Person,
        followed: Boolean,
        source: String,
    ): Result {
        val change = Change(
            key = ChangeKey(session = localSource.session, personId = person.ids.trakt),
            person = person,
            followed = followed,
            source = source,
        )
        latestChanges[change.key] = change
        if (change.key !in confirmedFollows) {
            confirmedFollows[change.key] = localSource.contains(change.key.personId)
        }
        pendingFollows.update { it + (change.key.personId to confirmedFollows.getValue(change.key)) }
        updateLocal(person, followed)

        return withContext(NonCancellable) {
            mutex.withLock {
                try {
                    send(change)
                } finally {
                    if (isLatest(change)) {
                        latestChanges.remove(change.key)
                        confirmedFollows.remove(change.key)
                        pendingFollows.update { it - change.key.personId }
                    }
                }
            }
        }
    }

    /**
     * Returns once every change made so far was sent, so a read after it has them.
     */
    suspend fun awaitSent() {
        mutex.withLock { }
    }

    private suspend fun send(change: Change): Result {
        val personId = change.key.personId
        if (isSignedOut(change) || localSource.contains(personId) != change.followed) {
            return Result.Replaced
        }

        return try {
            when {
                change.followed -> remoteSource.followPerson(personId)
                else -> remoteSource.unfollowPerson(personId)
            }
            confirmedFollows[change.key] = change.followed
            analytics.logFollowPerson(
                action = if (change.followed) "follow" else "unfollow",
                source = change.source,
            )
            Result.Saved
        } catch (error: Exception) {
            error.rethrowCancellation()
            undo(change, error)
        }
    }

    private fun undo(
        change: Change,
        error: Exception,
    ): Result {
        if (isSignedOut(change) || !isLatest(change)) {
            Timber.recordError(error)
            return Result.Replaced
        }
        updateLocal(change.person, confirmedFollows.getValue(change.key))

        if (error.getHttpCode() == HTTP_ERROR_TRAKT_VIP_LIMIT) {
            return Result.LimitReached
        }
        Timber.recordError(error)
        return Result.Failed
    }

    private fun isSignedOut(change: Change): Boolean {
        return change.key.session != localSource.session
    }

    private fun isLatest(change: Change): Boolean {
        return latestChanges[change.key] === change
    }

    private fun updateLocal(
        person: Person,
        followed: Boolean,
    ) {
        when {
            followed -> localSource.add(FollowedPerson(person = person, followedAt = nowUtcInstant()))
            else -> localSource.remove(person.ids.trakt)
        }
    }

    enum class Result {
        Saved,
        Replaced,
        LimitReached,
        Failed,
    }

    private data class ChangeKey(
        val session: Int,
        val personId: TraktId,
    )

    private class Change(
        val key: ChangeKey,
        val person: Person,
        val followed: Boolean,
        val source: String,
    )
}
