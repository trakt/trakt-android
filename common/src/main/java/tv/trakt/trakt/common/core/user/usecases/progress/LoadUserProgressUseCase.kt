package tv.trakt.trakt.common.core.user.usecases.progress

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.sync.model.ProgressItem
import tv.trakt.trakt.common.data.local.UserProgressLocalSource
import tv.trakt.trakt.common.data.remote.UserRemoteSource
import tv.trakt.trakt.common.data.remote.WATCHED_MOVIES_LIMIT
import tv.trakt.trakt.common.helpers.extensions.isValidTraktDate
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.model.Ids
import tv.trakt.trakt.common.model.MovieProgress
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.model.toSlugId
import tv.trakt.trakt.common.model.toTraktId

class LoadUserProgressUseCase(
    private val remoteSource: UserRemoteSource,
    private val localSource: UserProgressLocalSource,
    private val dataChanges: DataChanges,
) {
    suspend fun loadLocalShows(): ImmutableList<ProgressItem.ShowItem> {
        return localSource.getShows()
            .toImmutableList()
    }

    suspend fun loadLocalMovies(): ImmutableList<ProgressItem.MovieItem> {
        return localSource.getMovies()
            .toImmutableList()
    }

    suspend fun isShowsLoaded(): Boolean {
        return localSource.isShowsLoaded()
    }

    suspend fun isMoviesLoaded(): Boolean {
        return localSource.isMoviesLoaded()
    }

    suspend fun isLoaded(): Boolean {
        return localSource.isShowsLoaded() && localSource.isMoviesLoaded()
    }

    suspend fun loadMoviesProgress(notifyUpdate: Boolean = true): ImmutableList<ProgressItem.MovieItem> {
        val progress = mutableMapOf<String, List<String>>()
        var page = 1

        while (true) {
            val pageResponse = remoteSource.getWatchedMovies(Pagination(page = page, limit = WATCHED_MOVIES_LIMIT))
            if (pageResponse.isEmpty()) {
                break
            }
            progress.putAll(pageResponse)
            page++
        }

        val response = progress
            .mapNotNull { (movieId, plays) ->
                val allPlays = plays
                    .filter { it.isValidTraktDate() }
                    .map { it.toInstant() }
                val lastWatchedAt = allPlays.maxOrNull() ?: return@mapNotNull null

                ProgressItem.MovieItem(
                    plays = allPlays.toImmutableList(),
                    movie = MovieProgress(
                        Ids(
                            trakt = movieId.toInt().toTraktId(),
                            slug = "".toSlugId(),
                        ),
                    ),
                    lastWatchedAt = lastWatchedAt,
                )
            }

        with(localSource) {
            setMovies(response)
        }

        return response
            .toImmutableList()
            .also {
                if (notifyUpdate) {
                    dataChanges.notify(Kind.Progress)
                }
            }
    }

    suspend fun loadShowsProgress(notifyUpdate: Boolean = true): ImmutableList<ProgressItem.ShowItem> {
        val progress = mutableMapOf<String, Map<String, Map<String, List<String>>>>()
        var page = 1

        while (true) {
            val pageResponse = remoteSource.getWatchedShows(Pagination(page = page, limit = 1000))
            if (pageResponse.isEmpty()) break
            progress.putAll(pageResponse)
            page++
        }

        val response = progress
            .mapNotNull { entry ->
                val showId = entry.key.toInt().toTraktId()
                val seasons = entry.value.mapNotNull { seasonKey ->
                    val (seasonId, seasonNumber) = seasonKey.key.split("|")

                    val episodes = seasonKey.value.mapNotNull { episodeKey ->
                        val episodePlays = episodeKey.value
                            .filter { it.isValidTraktDate() }
                            .map { it.toInstant() }
                        val lastWatchedAt = episodePlays.maxOrNull() ?: return@mapNotNull null

                        ProgressItem.ShowItem.Episode(
                            id = episodeKey.key.toInt().toTraktId(),
                            plays = episodePlays.toImmutableList(),
                            playsDistinct = 1,
                            special = seasonNumber == "0",
                            lastWatchedAt = lastWatchedAt,
                        )
                    }

                    if (episodes.isEmpty()) return@mapNotNull null

                    ProgressItem.ShowItem.Season(
                        id = seasonId.toInt().toTraktId(),
                        number = seasonNumber.toInt(),
                        episodes = episodes.toImmutableList(),
                    )
                }

                if (seasons.isEmpty()) return@mapNotNull null

                ProgressItem.ShowItem(
                    showId = showId,
                    seasons = seasons.toImmutableList(),
                )
            }

        with(localSource) {
            setShows(response)
        }

        return response
            .toImmutableList()
            .also {
                if (notifyUpdate) {
                    dataChanges.notify(Kind.Progress)
                }
            }
    }

    suspend fun loadProgress() {
        return coroutineScope {
            val showsAsync = async { loadShowsProgress(notifyUpdate = false) }
            val moviesAsync = async { loadMoviesProgress(notifyUpdate = false) }

            showsAsync.await()
            moviesAsync.await()

            dataChanges.notify(Kind.Progress)
        }
    }
}
