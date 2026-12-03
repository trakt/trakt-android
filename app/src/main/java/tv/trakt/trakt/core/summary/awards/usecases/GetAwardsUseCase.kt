package tv.trakt.trakt.core.summary.awards.usecases

import tv.trakt.trakt.common.data.remote.MoviesRemoteSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.awards.AwardEntry
import tv.trakt.trakt.core.summary.awards.model.AwardGroup

internal class GetAwardsUseCase(
    private val moviesRemoteSource: MoviesRemoteSource,
    private val showsRemoteSource: ShowsRemoteSource,
) {
    suspend fun getAwards(
        type: MediaType,
        id: TraktId,
    ): List<AwardGroup> {
        val dtos = when (type) {
            MediaType.Show -> showsRemoteSource.getAwards(id)
            else -> moviesRemoteSource.getAwards(id)
        }
        return AwardGroup.fromEntries(dtos.map(AwardEntry::fromDto))
    }
}
