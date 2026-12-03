package tv.trakt.trakt.core.summary.recap.usecases

import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.data.remote.RecapRemoteSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.common.model.recap.ShowRecapStory
import tv.trakt.trakt.core.summary.recap.model.CaughtUp

internal class GetSeasonRecapUseCase(
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val showsRemoteSource: ShowsRemoteSource,
    private val recapRemoteSource: RecapRemoteSource,
) {
    suspend fun getCaughtUp(showId: TraktId): CaughtUp? {
        val progress = when {
            loadUserProgressUseCase.isShowsLoaded() -> loadUserProgressUseCase.loadLocalShows()
            else -> loadUserProgressUseCase.loadShowsProgress(notifyUpdate = false)
        }.firstOrNull { it.showId == showId } ?: return null

        val watched = progress.seasons.associate { season ->
            season.number to season.episodes.count { it.plays.isNotEmpty() }
        }

        val seasons = showsRemoteSource.getSeasons(showId)
            .map { Season.fromDto(it) }
            .filter { !it.isSpecial && (it.airedEpisodes ?: 0) > 0 }

        val finished = seasons.filter { (watched[it.number] ?: 0) >= (it.airedEpisodes ?: 0) }
        val latest = finished.maxByOrNull { it.number } ?: return null

        return CaughtUp(
            season = latest.number,
            episodes = latest.airedEpisodes ?: 0,
            seasons = seasons.map { it.number },
        )
    }

    suspend fun getRecap(
        showId: TraktId,
        season: Int,
    ): SeasonRecap? {
        return recapRemoteSource.getSeasonRecap(showId, season)?.let { SeasonRecap.fromDto(it) }
    }

    suspend fun getStory(
        showId: TraktId,
        through: Int,
    ): ShowRecapStory? {
        return recapRemoteSource.getShowRecapStory(showId, through)?.let { ShowRecapStory.fromDto(it) }
    }
}
