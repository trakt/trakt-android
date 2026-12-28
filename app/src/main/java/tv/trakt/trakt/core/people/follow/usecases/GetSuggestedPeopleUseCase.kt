package tv.trakt.trakt.core.people.follow.usecases

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.data.local.FollowedPeopleLocalSource
import tv.trakt.trakt.common.data.remote.PeopleFollowRemoteSource
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.SuggestedPeople

internal class GetSuggestedPeopleUseCase(
    private val remoteSource: PeopleFollowRemoteSource,
    private val localFollowedSource: FollowedPeopleLocalSource,
    private val analytics: Analytics,
    private val dataChanges: DataChanges,
) {
    private val mutex = Mutex()

    /**
     * Waits for hides that are still being sent, so the answer has them.
     */
    suspend fun getPeople(): SuggestedPeople {
        mutex.withLock { }
        return SuggestedPeople.fromDto(remoteSource.getSuggestedPeople())
    }

    /**
     * After signing out, waiting taps are not sent.
     */
    suspend fun setHidden(
        personId: TraktId,
        hidden: Boolean,
        source: String,
        origin: ChangeOrigin,
    ) {
        val session = localFollowedSource.session
        withContext(NonCancellable) {
            mutex.withLock {
                if (localFollowedSource.session !== session) {
                    return@withContext
                }
                when {
                    hidden -> remoteSource.hideSuggestedPerson(personId)
                    else -> remoteSource.unhideSuggestedPerson(personId)
                }
            }
            dataChanges.notify(Kind.SuggestedPeople, origin = origin)
            analytics.logHidePerson(
                action = if (hidden) "hide" else "undo",
                source = source,
            )
        }
    }
}
