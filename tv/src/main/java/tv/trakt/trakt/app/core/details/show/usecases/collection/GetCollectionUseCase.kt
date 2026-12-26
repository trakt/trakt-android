package tv.trakt.trakt.app.core.details.show.usecases.collection

import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.app.core.sync.data.local.shows.ShowsSyncLocalSource
import tv.trakt.trakt.common.data.remote.ShowsSyncRemoteSource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.isValidTraktDate
import tv.trakt.trakt.common.helpers.extensions.toZonedDateTime
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.sorting.Sorting
import tv.trakt.trakt.common.model.sync.WatchedShow
import tv.trakt.trakt.common.model.toTraktId

internal class GetCollectionUseCase(
    private val remoteSource: ShowsSyncRemoteSource,
    private val syncLocalSource: ShowsSyncLocalSource,
) {
    suspend fun getWatchedShow(show: Show): WatchedShow? {
        var localWatched = syncLocalSource.getWatched()
        if (localWatched == null) {
            val remoteWatched = remoteSource
                .getWatched()
                .mapNotNull { entry ->
                    val showId = entry.key.toInt().toTraktId()

                    val seasons = entry.value.mapNotNull { seasonKey ->
                        val episodes = seasonKey.value.mapNotNull { episodeKey ->
                            val episodePlays = episodeKey.value
                                .filter { it.isValidTraktDate() }
                                .map { it.toZonedDateTime() }
                            val lastWatchedAt = episodePlays.maxOrNull() ?: return@mapNotNull null

                            WatchedShow.Episode(
                                id = episodeKey.key.toInt().toTraktId(),
                                plays = episodePlays.size,
                                playsDistinct = 1,
                                lastWatchedAt = lastWatchedAt,
                            )
                        }

                        if (episodes.isEmpty()) return@mapNotNull null

                        val (seasonId, seasonNumber) = seasonKey.key.split("|")
                        WatchedShow.Season(
                            id = seasonId.toInt().toTraktId(),
                            number = seasonNumber.toInt(),
                            episodes = episodes.toImmutableList(),
                        )
                    }

                    if (seasons.isEmpty()) return@mapNotNull null

                    WatchedShow(
                        showId = showId,
                        episodesPlays = seasons
                            .flatMap { it.episodes }
                            .sumOf { it.plays },
                        episodesPlaysWithoutSpecials = seasons
                            .filter { it.number != 0 }
                            .flatMap { it.episodes }
                            .sumOf { it.plays },
                        episodesAired = show.airedEpisodes,
                        lastWatchedAt = seasons
                            .flatMap { it.episodes }
                            .maxOf { it.lastWatchedAt },
                    )
                }

            syncLocalSource.saveWatched(remoteWatched, null)
            localWatched = remoteWatched.associateBy { it.showId }
        }

        return localWatched[show.ids.trakt]
    }

    suspend fun getWatchlistShow(showId: TraktId): TraktId? {
        var localWatchlist = syncLocalSource.getWatchlist()

        if (localWatchlist == null) {
            val remoteWatchlist = remoteSource
                .getWatchlist(Sorting.RecentlyAdded)
                .asyncMap { it.show.ids.trakt.toTraktId() }
                .toSet()

            syncLocalSource.saveWatchlist(remoteWatchlist, null)
            localWatchlist = remoteWatchlist.toSet()
        }

        return localWatchlist
            .find { it.value == showId.value }
    }
}
