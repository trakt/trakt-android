package tv.trakt.trakt.core.summary.awards.usecases

import tv.trakt.trakt.common.data.remote.MoviesRemoteSource
import tv.trakt.trakt.common.data.remote.PeopleRemoteSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.model.awards.AwardEntry
import tv.trakt.trakt.core.summary.awards.model.AwardsTarget

internal class GetAwardsUseCase(
    private val moviesRemoteSource: MoviesRemoteSource,
    private val showsRemoteSource: ShowsRemoteSource,
    private val peopleRemoteSource: PeopleRemoteSource,
) {
    suspend fun getAwards(target: AwardsTarget): List<AwardEntry> {
        return when (target) {
            is AwardsTarget.Movie -> moviesRemoteSource.getAwards(target.id).map(AwardEntry::fromDto)
            is AwardsTarget.Show -> showsRemoteSource.getAwards(target.id).map(AwardEntry::fromDto)
            is AwardsTarget.Person -> peopleRemoteSource.getAwards(target.id).map(AwardEntry::fromDto)
        }
    }
}
