package tv.trakt.trakt.core.people.follow.usecases

import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
    private val latestChanges = mutableMapOf<TraktId, Any>()

    fun observeFollowedIds(): Flow<ImmutableSet<TraktId>> {
        return localSource.people
            .map { people -> people.orEmpty().map { it.id }.toImmutableSet() }
            .distinctUntilChanged()
    }

    /**
     * Shows the change at once and sends it after earlier ones, even when the screen closes.
     * A tap that was reversed while it waited is not sent, and a failed one is only undone when no later tap replaced it.
     * After signing out, waiting taps are neither sent nor undone.
     */
    suspend fun setFollowed(
        person: Person,
        followed: Boolean,
        source: String,
    ): Result {
        val id = person.ids.trakt
        val change = Any()
        val session = localSource.session
        latestChanges[id] = change
        updateLocal(person, followed)

        return withContext(NonCancellable) {
            mutex.withLock {
                if (localSource.session !== session || localSource.contains(id) != followed) {
                    return@withLock Result.Saved
                }

                try {
                    when {
                        followed -> remoteSource.followPerson(id)
                        else -> remoteSource.unfollowPerson(id)
                    }
                    analytics.logFollowPerson(
                        action = if (followed) "follow" else "unfollow",
                        source = source,
                    )
                    Result.Saved
                } catch (error: Exception) {
                    error.rethrowCancellation()
                    if (localSource.session !== session || latestChanges[id] !== change) {
                        Timber.recordError(error)
                        return@withLock Result.Replaced
                    }
                    updateLocal(person, !followed)

                    if (error.getHttpCode() == HTTP_ERROR_TRAKT_VIP_LIMIT) {
                        Result.LimitReached
                    } else {
                        Timber.recordError(error)
                        Result.Failed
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
}
