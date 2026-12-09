package tv.trakt.trakt.core.home.sections.upnext.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.home.model.Progress
import tv.trakt.trakt.common.core.home.model.UpNextItem
import tv.trakt.trakt.common.core.home.model.UpNextMovie
import tv.trakt.trakt.common.core.home.model.UpNextShow
import tv.trakt.trakt.common.core.translations.model.LocalizedTitles
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.local.EpisodeLocalSource
import tv.trakt.trakt.common.data.local.HomeUpNextLocalSource
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.data.remote.MoviesSyncRemoteSource
import tv.trakt.trakt.common.data.remote.ShowsSyncRemoteSource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.helpers.extensions.toZonedDateTime
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.sorting.SortOrder
import tv.trakt.trakt.core.home.sections.upnext.model.UpNextSorting
import tv.trakt.trakt.core.home.sections.upnext.model.interleaveUpNext

internal class GetUpNextUseCase(
    private val remoteShowsSyncSource: ShowsSyncRemoteSource,
    private val remoteMoviesSyncSource: MoviesSyncRemoteSource,
    private val localDataSource: HomeUpNextLocalSource,
    private val localShowSource: ShowLocalSource,
    private val localMovieSource: MovieLocalSource,
    private val localEpisodeSource: EpisodeLocalSource,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    suspend fun getLocalUpNext(limit: Int): ImmutableList<UpNextItem> {
        return localDataSource.getItems()
            .sortedByDescending { it.sortKey }
            .take(limit)
            .toImmutableList()
    }

    suspend fun getUpNext(
        page: Int,
        limit: Int,
        filters: GlobalFilter?,
        skipLocal: Boolean = false,
        sorting: UpNextSorting = UpNextSorting.Default,
    ): ImmutableList<UpNextItem> {
        val shows = getRemoteShows(page, limit, filters, sorting)
        val movies = getRemoteMovies(page, limit)

        val items = when {
            sorting.isDefault -> {
                when (sorting.order) {
                    SortOrder.Asc -> (shows + movies).sortedBy { it.sortKey }
                    SortOrder.Desc -> (shows + movies).sortedByDescending { it.sortKey }
                }
            }
            else -> {
                interleaveUpNext(shows, movies, sorting)
            }
        }

        return items
            .distinctBy { it.key }
            .localized()
            .toImmutableList()
            .also {
                if (!skipLocal && sorting == UpNextSorting.Default) {
                    when (page) {
                        1 -> localDataSource.setItems(items = it)
                        else -> localDataSource.addItems(items = it)
                    }
                }

                val shows = it.filterIsInstance<UpNextShow>().asyncMap { item -> item.show }
                val movies = it.filterIsInstance<UpNextMovie>().asyncMap { item -> item.movie }
                val episodes = it.filterIsInstance<UpNextShow>().asyncMap { item -> item.progress.nextEpisode }

                localShowSource.upsertShows(shows)
                localMovieSource.upsertMovies(movies)
                localEpisodeSource.upsertEpisodes(episodes.filterNotNull())
            }
    }

    private suspend fun getRemoteShows(
        page: Int,
        limit: Int,
        filters: GlobalFilter?,
        sorting: UpNextSorting,
    ): List<UpNextShow> {
        val remoteItems = remoteShowsSyncSource.getUpNext(
            limit = limit,
            page = page,
            intent = "continue",
            sortHow = if (sorting == UpNextSorting.Default) null else sorting.order.value,
            sortBy = sorting.type.apiValue,
            filters = filters,
        )

        return remoteItems
            .mapNotNull { item ->
                val nextEpisode = item.progress.nextEpisode?.let {
                    Episode.fromDto(it)
                } ?: return@mapNotNull null

                UpNextShow(
                    show = Show.fromDto(item.show),
                    progress = Progress(
                        lastWatchedAt = item.progress.lastWatchedAt?.toZonedDateTime(),
                        aired = item.progress.aired,
                        completed = item.progress.completed,
                        stats = item.progress.stats?.let {
                            Progress.Stats(
                                playCount = it.playCount,
                                minutesWatched = it.minutesWatched,
                                minutesLeft = it.minutesLeft,
                            )
                        },
                        lastEpisode = item.progress.lastEpisode?.let { Episode.fromDto(it) },
                        nextEpisode = nextEpisode,
                        // FIXME: progress.last_episode is the user's furthest watched episode, not the
                        //  show's latest aired episode, so we can't compare directly. As a proxy, treat
                        //  the next episode as the latest aired when remaining (aired - completed) is 1
                        //  or less - i.e. no further aired episode exists beyond the displayed one.
                        //  Replace once the API surfaces an absolute "latest aired episode" reference.
                        isLatestAired = (item.progress.aired - item.progress.completed) <= 1,
                    ),
                )
            }
    }

    private suspend fun getRemoteMovies(
        page: Int,
        limit: Int,
    ): List<UpNextMovie> {
        val remoteItems = remoteMoviesSyncSource.getPlaybackProgress(
            limit = limit,
            page = page,
        )

        return remoteItems
            .asyncMap { item ->
                UpNextMovie(
                    movie = Movie.fromDto(item.movie),
                    progress = UpNextMovie.Progress(
                        id = item.id,
                        progress = item.progress,
                        pausedAt = item.pausedAt.toInstant(),
                    ),
                )
            }
    }

    private suspend fun List<UpNextItem>.localized(): List<UpNextItem> {
        val shows = filterIsInstance<UpNextShow>()
        val titles = getLocalizedTitlesUseCase.getTitles(
            movieIds = filterIsInstance<UpNextMovie>().map { it.movie.ids.trakt },
            showIds = shows.map { it.show.ids.trakt },
            episodeIds = shows.mapNotNull { it.progress.nextEpisode?.ids?.trakt },
        )
        return map { it.localized(titles) }
    }
}

private fun UpNextItem.localized(titles: LocalizedTitles): UpNextItem {
    return when (this) {
        is UpNextShow -> {
            copy(
                show = titles.show(show),
                progress = progress.copy(
                    nextEpisode = progress.nextEpisode?.let(titles::episode),
                ),
            )
        }
        is UpNextMovie -> {
            copy(movie = titles.movie(movie))
        }
    }
}
