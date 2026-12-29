package tv.trakt.trakt.core.people.follow.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.StateFlow
import tv.trakt.trakt.common.data.local.FollowedPeopleLocalSource
import tv.trakt.trakt.common.data.local.PeopleLocalSource
import tv.trakt.trakt.common.data.remote.PeopleFollowRemoteSource
import tv.trakt.trakt.common.model.people.FollowedPerson
import tv.trakt.trakt.common.model.people.FollowedPersonTitle

private const val TITLES_LIMIT = 100

internal class GetFollowedPeopleUseCase(
    private val localSource: FollowedPeopleLocalSource,
    private val peopleLocalSource: PeopleLocalSource,
    private val remoteSource: PeopleFollowRemoteSource,
    private val followPersonUseCase: FollowPersonUseCase,
) {
    fun observePeople(): StateFlow<List<FollowedPerson>?> {
        return localSource.people
    }

    /**
     * False when [observePeople] has nothing yet, or only people tapped before the first load.
     */
    fun isLoaded(): Boolean {
        return localSource.isLoaded
    }

    /**
     * Fetches again when a tap changed the list meanwhile, so the result has both.
     */
    suspend fun loadPeople() {
        val session = localSource.session
        do {
            followPersonUseCase.awaitSent()
            val previous = localSource.people.value
            val people = remoteSource.getFollowedPeople().map(FollowedPerson::fromDto)
            peopleLocalSource.upsertPeople(people.map { it.person })
            val isWritten = localSource.replace(
                session = session,
                previous = previous,
                people = people,
            )
        } while (!isWritten && session == localSource.session)
    }

    suspend fun loadPeopleIfMissing() {
        if (!localSource.isLoaded) {
            loadPeople()
        }
    }

    fun getLocalTitles(): List<FollowedPersonTitle>? {
        return localSource.titles
    }

    suspend fun getTitles(): ImmutableList<FollowedPersonTitle> {
        val session = localSource.session
        followPersonUseCase.awaitSent()
        return remoteSource.getFollowedPeopleTitles(limit = TITLES_LIMIT)
            .mapNotNull(FollowedPersonTitle::fromDto)
            .toImmutableList()
            .also { localSource.replaceTitles(session = session, titles = it) }
    }
}
