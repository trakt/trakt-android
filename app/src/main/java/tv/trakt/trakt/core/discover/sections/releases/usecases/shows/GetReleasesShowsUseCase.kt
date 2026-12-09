package tv.trakt.trakt.core.discover.sections.releases.usecases.shows

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.local.EpisodeLocalSource
import tv.trakt.trakt.common.data.local.ReleasesShowsLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.helpers.extensions.toLocalDay
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.calendar.CalendarItem.EpisodeItem
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.core.discover.sections.releases.model.ReleaseType
import tv.trakt.trakt.core.discover.sections.releases.model.ReleaseType.All
import tv.trakt.trakt.core.discover.sections.releases.model.ReleaseType.Finale
import tv.trakt.trakt.core.discover.sections.releases.model.ReleaseType.Premiere
import java.time.Instant

internal class GetReleasesShowsUseCase(
    private val remoteSource: ShowsRemoteSource,
    private val localSource: ReleasesShowsLocalSource,
    private val localShowSource: ShowLocalSource,
    private val localEpisodeSource: EpisodeLocalSource,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    suspend fun clearLocal() {
        localSource.clear()
    }

    suspend fun getLocalShows(): ImmutableList<EpisodeItem> {
        return localSource.getItems()
            .toImmutableList()
            .also {
                localShowSource.upsertShows(it.map { item -> item.show })
                localEpisodeSource.upsertEpisodes(it.flatMap { item -> item.episodes })
            }
    }

    suspend fun getShows(
        startDate: Instant,
        days: Int,
        skipLocal: Boolean = false,
        filters: GlobalFilter,
        type: ReleaseType = All,
    ): ImmutableList<EpisodeItem> {
        val data = when (type) {
            All -> {
                remoteSource.getReleases(
                    startDate = startDate,
                    days = days,
                    filters = filters,
                ).mapNotNull {
                    val show = it.show ?: return@mapNotNull null
                    val episode = it.episode ?: return@mapNotNull null
                    Show.fromDto(show) to Episode.fromDto(episode)
                }
            }
            Premiere -> {
                remoteSource.getReleasesPremieres(
                    startDate = startDate,
                    days = days,
                    filters = filters,
                ).map {
                    Show.fromDto(it.show) to Episode.fromDto(it.episode)
                }
            }
            Finale -> {
                remoteSource.getReleasesFinales(
                    startDate = startDate,
                    days = days,
                    filters = filters,
                ).map {
                    Show.fromDto(it.show) to Episode.fromDto(it.episode)
                }
            }
        }

        return data
            .filter { it.second.season > 0 }
            // Group a show's episodes that share the same release day into one item,
            // so a same-day batch renders as a single card with a combined list.
            .groupBy { (show, episode) -> show.ids.trakt to episode.releasedAt?.toLocalDay() }
            .map { (_, entries) ->
                val episodes = entries
                    .map { (_, episode) -> episode }
                    .sortedBy { it.number }
                    .toImmutableList()

                EpisodeItem(
                    watched = false,
                    episodes = episodes,
                    show = entries.first().first,
                    isFullSeason = episodes.isFullSeason(),
                )
            }
            .localized()
            .toImmutableList()
            .also { shows ->
                if (!skipLocal) {
                    localSource.setItems(items = shows)
                }

                localShowSource.upsertShows(shows.map { it.show })
                localEpisodeSource.upsertEpisodes(shows.flatMap { it.episodes })
            }
    }

    private suspend fun List<EpisodeItem>.localized(): List<EpisodeItem> {
        val titles = getLocalizedTitlesUseCase.getTitles(
            showIds = map { it.show.ids.trakt },
            episodeIds = flatMap { item -> item.episodes.map { it.ids.trakt } },
        )
        return map(titles::calendarItem)
    }
}

// A same-day batch is a full season when it spans more than one episode and
// carries both the season premiere and the season finale.
private fun List<Episode>.isFullSeason(): Boolean {
    if (size <= 1) return false
    val hasPremiere = any { it.type?.isPremiere == true }
    val hasFinale = any { it.type?.isFinale == true }
    return hasPremiere && hasFinale
}
