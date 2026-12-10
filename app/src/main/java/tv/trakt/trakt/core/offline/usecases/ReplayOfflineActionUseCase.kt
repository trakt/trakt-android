package tv.trakt.trakt.core.offline.usecases

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import tv.trakt.trakt.common.core.favorites.usecases.UpdateMovieFavoritesUseCase
import tv.trakt.trakt.common.core.favorites.usecases.UpdateShowFavoritesUseCase
import tv.trakt.trakt.common.core.ratings.usecases.DeleteRatingUseCase
import tv.trakt.trakt.common.core.ratings.usecases.PostRatingUseCase
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.model.CustomDate
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.ReleaseDate
import tv.trakt.trakt.common.model.SeasonEpisode
import tv.trakt.trakt.common.model.UnknownDate
import tv.trakt.trakt.core.offline.OfflineReplay
import tv.trakt.trakt.core.offline.model.OfflineAction
import tv.trakt.trakt.core.sync.usecases.UpdateEpisodeHistoryUseCase
import tv.trakt.trakt.core.sync.usecases.UpdateMovieHistoryUseCase
import tv.trakt.trakt.core.sync.usecases.UpdateMovieWatchlistUseCase
import tv.trakt.trakt.core.sync.usecases.UpdateShowHistoryUseCase
import tv.trakt.trakt.core.sync.usecases.UpdateShowWatchlistUseCase

internal class ReplayOfflineActionUseCase(
    private val updateMovieWatchlistUseCase: UpdateMovieWatchlistUseCase,
    private val updateShowWatchlistUseCase: UpdateShowWatchlistUseCase,
    private val updateMovieFavoritesUseCase: UpdateMovieFavoritesUseCase,
    private val updateShowFavoritesUseCase: UpdateShowFavoritesUseCase,
    private val updateMovieHistoryUseCase: UpdateMovieHistoryUseCase,
    private val updateShowHistoryUseCase: UpdateShowHistoryUseCase,
    private val updateEpisodeHistoryUseCase: UpdateEpisodeHistoryUseCase,
    private val postRatingUseCase: PostRatingUseCase,
    private val deleteRatingUseCase: DeleteRatingUseCase,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val dataChanges: DataChanges,
) {
    suspend fun replay(
        action: OfflineAction,
        replay: OfflineReplay,
    ) {
        withContext(replay) {
            when (action) {
                is OfflineAction.Watchlist -> replayWatchlist(action)
                is OfflineAction.Favorites -> replayFavorites(action)
                is OfflineAction.PostRating -> replayRating(action)
                is OfflineAction.MediaHistory -> replayMediaHistory(action)
                is OfflineAction.EpisodeHistory -> replayEpisodeHistory(action)
            }
        }
    }

    private suspend fun replayWatchlist(action: OfflineAction.Watchlist) {
        when (action) {
            is OfflineAction.AddMovieToWatchlist -> updateMovieWatchlistUseCase.addToWatchlist(action.movie)
            is OfflineAction.RemoveMovieFromWatchlist -> updateMovieWatchlistUseCase.removeFromWatchlist(action.movieId)
            is OfflineAction.AddShowToWatchlist -> updateShowWatchlistUseCase.addToWatchlist(action.show)
            is OfflineAction.RemoveShowFromWatchlist -> updateShowWatchlistUseCase.removeFromWatchlist(action.showId)
        }
    }

    private suspend fun replayFavorites(action: OfflineAction.Favorites) {
        when (action) {
            is OfflineAction.AddMovieToFavorites -> updateMovieFavoritesUseCase.addToFavorites(action.movie)
            is OfflineAction.RemoveMovieFromFavorites -> updateMovieFavoritesUseCase.removeFromFavorites(action.movieId)
            is OfflineAction.AddShowToFavorites -> updateShowFavoritesUseCase.addToFavorites(action.show)
            is OfflineAction.RemoveShowFromFavorites -> updateShowFavoritesUseCase.removeFromFavorites(action.showId)
        }
    }

    private suspend fun replayRating(action: OfflineAction.PostRating) {
        if (action.rating > 0) {
            postRatingUseCase.postRating(
                mediaId = action.mediaId,
                mediaType = action.mediaType,
                rating = action.rating,
            )
        } else {
            deleteRatingUseCase.deleteRating(
                mediaId = action.mediaId,
                mediaType = action.mediaType,
            )
        }
        currentCoroutineContext()[OfflineReplay]?.markApplied()

        when (action.mediaType) {
            MediaType.Show -> loadUserRatingsUseCase.loadShows()
            MediaType.Movie -> loadUserRatingsUseCase.loadMovies()
            MediaType.Episode -> loadUserRatingsUseCase.loadEpisodes()
            MediaType.Season -> loadUserRatingsUseCase.loadSeasons()
        }
        dataChanges.notify(Kind.Ratings)
    }

    private suspend fun replayMediaHistory(action: OfflineAction.MediaHistory) {
        when (action) {
            is OfflineAction.AddMovieToHistory -> {
                updateMovieHistoryUseCase.addToWatched(
                    movieId = action.movieId,
                    customDate = action.watchedAt.toDateSelection(),
                )
            }
            is OfflineAction.RemoveMovieFromHistory -> {
                updateMovieHistoryUseCase.removeAllFromHistory(action.movieId)
            }
            is OfflineAction.RemoveMoviePlay -> {
                updateMovieHistoryUseCase.removePlayFromHistory(
                    playId = action.playId,
                    movieId = action.movieId,
                )
            }
            is OfflineAction.AddShowToHistory -> {
                updateShowHistoryUseCase.addToWatched(
                    showId = action.showId,
                    customDate = action.watchedAt.toDateSelection(),
                    watchAgain = action.watchAgain,
                )
            }
            is OfflineAction.RemoveShowFromHistory -> {
                updateShowHistoryUseCase.removeAllFromHistory(action.showId)
            }
        }
    }

    private suspend fun replayEpisodeHistory(action: OfflineAction.EpisodeHistory) {
        when (action) {
            is OfflineAction.AddEpisodeToHistory -> {
                updateEpisodeHistoryUseCase.addToHistory(
                    episodeId = action.episodeId,
                    customDate = action.watchedAt.toDateSelection(),
                )
            }
            is OfflineAction.AddShowEpisodeToHistory -> {
                updateEpisodeHistoryUseCase.addToHistory(
                    showId = action.showId,
                    seasonEpisode = SeasonEpisode(
                        season = action.season,
                        episode = action.episode,
                    ),
                    customDate = action.watchedAt.toDateSelection(),
                )
            }
            is OfflineAction.AddEpisodesToHistory -> {
                updateEpisodeHistoryUseCase.addToHistory(
                    episodeIds = action.episodeIds,
                    customDate = action.watchedAt.toDateSelection(),
                )
            }
            is OfflineAction.AddDatedEpisodesToHistory -> {
                updateEpisodeHistoryUseCase.addToHistory(
                    episodes = action.episodes,
                )
            }
            is OfflineAction.RemoveEpisodeFromHistory -> {
                updateEpisodeHistoryUseCase.removeEpisodeFromHistory(
                    episodeId = action.episodeId.value,
                )
            }
            is OfflineAction.RemoveEpisodesFromHistory -> {
                updateEpisodeHistoryUseCase.removeEpisodesFromHistory(
                    episodeIds = action.episodeIds,
                )
            }
            is OfflineAction.RemoveSeasonFromHistory -> {
                updateEpisodeHistoryUseCase.removeSeasonFromHistory(
                    seasonId = action.seasonId.value,
                )
            }
            is OfflineAction.RemoveEpisodePlay -> {
                updateEpisodeHistoryUseCase.removePlayFromHistory(
                    playId = action.playId,
                    episodeId = action.episodeId,
                )
            }
        }
    }

    private fun String.toDateSelection(): DateSelectionResult {
        return when (this) {
            ReleaseDate.dateString -> ReleaseDate
            UnknownDate.dateString -> UnknownDate
            else -> CustomDate(toInstant())
        }
    }
}
