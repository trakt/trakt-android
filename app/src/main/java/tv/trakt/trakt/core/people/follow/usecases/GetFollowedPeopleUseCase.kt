package tv.trakt.trakt.core.people.follow.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.StateFlow
import tv.trakt.trakt.common.data.local.FollowedPeopleLocalSource
import tv.trakt.trakt.common.data.remote.PeopleFollowRemoteSource
import tv.trakt.trakt.common.model.people.FollowedPerson
import tv.trakt.trakt.common.model.people.FollowedPersonTitle

private const val TITLES_LIMIT = 100

internal class GetFollowedPeopleUseCase(
    private val localSource: FollowedPeopleLocalSource,
    private val remoteSource: PeopleFollowRemoteSource,
    private val followPersonUseCase: FollowPersonUseCase,
) {
    fun observePeople(): StateFlow<List<FollowedPerson>?> {
        return localSource.people
    }

    suspend fun loadPeople() {
        followPersonUseCase.awaitSent()
        val session = localSource.session
        val previous = localSource.people.value
        localSource.replace(
            session = session,
            previous = previous,
            people = remoteSource.getFollowedPeople().map(FollowedPerson::fromDto),
        )
    }

    suspend fun loadPeopleIfMissing() {
        val session = localSource.session
        while (!localSource.isLoaded && localSource.session === session) {
            loadPeople()
        }
    }

    suspend fun getTitles(): ImmutableList<FollowedPersonTitle> {
        followPersonUseCase.awaitSent()
        return remoteSource.getFollowedPeopleTitles(limit = TITLES_LIMIT)
            .mapNotNull(FollowedPersonTitle::fromDto)
            .toImmutableList()
    }
}
