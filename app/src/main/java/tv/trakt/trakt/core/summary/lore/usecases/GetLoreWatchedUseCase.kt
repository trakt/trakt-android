package tv.trakt.trakt.core.summary.lore.usecases

import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableSet
import tv.trakt.trakt.common.core.sync.model.ProgressItem
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.core.summary.lore.model.LoreWatched

internal class GetLoreWatchedUseCase(
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val showLocalSource: ShowLocalSource,
    private val showsRemoteSource: ShowsRemoteSource,
) {
    suspend fun getWatched(shows: List<LoreTitle>): LoreWatched {
        return LoreWatched(
            movieIds = getWatchedMovies(),
            showIds = getWatchedShows(shows),
        )
    }

    /**
     * A show counts as seen once every aired episode outside specials is watched.
     */
    private suspend fun getWatchedShows(shows: List<LoreTitle>): ImmutableSet<TraktId> {
        if (shows.isEmpty()) {
            return persistentSetOf()
        }

        val progress = loadShows().associateBy { it.showId }

        return shows
            .filter { it.id in progress }
            .asyncMap { title ->
                val show = getShow(title.id)
                val item = progress.getValue(title.id)
                title.id.takeIf { show.airedEpisodes > 0 && item.isCompleted(show) }
            }
            .filterNotNull()
            .toImmutableSet()
    }

    suspend fun isFirstSeasonWatched(showId: TraktId): Boolean {
        val progress = loadShows().firstOrNull { it.showId == showId } ?: return false

        val watched = progress.seasons
            .firstOrNull { it.number == 1 }
            ?.episodes
            ?.count { it.plays.isNotEmpty() }
            ?: return false

        val aired = showsRemoteSource.getSeasons(showId)
            .map { Season.fromDto(it) }
            .firstOrNull { it.number == 1 }
            ?.airedEpisodes
            ?: 0

        return aired > 0 && watched >= aired
    }

    private suspend fun getWatchedMovies(): ImmutableSet<TraktId> {
        val movies = when {
            loadUserProgressUseCase.isMoviesLoaded() -> loadUserProgressUseCase.loadLocalMovies()
            else -> loadUserProgressUseCase.loadMoviesProgress(notifyUpdate = false)
        }
        return movies.map { it.mediaId }.toImmutableSet()
    }

    private suspend fun loadShows(): List<ProgressItem.ShowItem> {
        return when {
            loadUserProgressUseCase.isShowsLoaded() -> loadUserProgressUseCase.loadLocalShows()
            else -> loadUserProgressUseCase.loadShowsProgress(notifyUpdate = false)
        }
    }

    private suspend fun getShow(showId: TraktId): Show {
        return showLocalSource.getShow(showId)
            ?: Show.fromDto(showsRemoteSource.getShowDetails(showId)).also {
                showLocalSource.upsertShows(listOf(it))
            }
    }
}
