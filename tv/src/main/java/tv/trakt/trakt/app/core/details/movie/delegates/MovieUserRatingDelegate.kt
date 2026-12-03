package tv.trakt.trakt.app.core.details.movie.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.details.ratings.UserRatingState
import tv.trakt.trakt.app.core.details.ratings.usecases.ChangeFavoriteUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.ChangeRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.GetUserRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.IsFavoriteUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.IsWatchedUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.lists.usecases.ListItemLimitException
import tv.trakt.trakt.common.core.lists.usecases.toStringResource
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.StaticStringResource
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.resources.R

internal class MovieUserRatingDelegate private constructor(
    private val getUserRatingUseCase: GetUserRatingUseCase,
    private val changeRatingUseCase: ChangeRatingUseCase,
    private val isWatchedUseCase: IsWatchedUseCase,
    private val isFavoriteUseCase: IsFavoriteUseCase,
    private val changeFavoriteUseCase: ChangeFavoriteUseCase,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope,
    private val movieId: TraktId,
    private val onMessage: (StringResource) -> Unit,
    private val currentMovie: () -> Movie?,
) {
    private val userRatingState = MutableStateFlow(UserRatingState())

    private var userDataLoaded = false

    val userRating = userRatingState.asStateFlow()

    fun load() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val mediaId = movieId
                coroutineScope {
                    val ratingAsync = async { getUserRatingUseCase.getRating(mediaId, MediaType.Movie) }
                    val watchedAsync = async { isWatchedUseCase.isMovieWatched(mediaId) }
                    val favoriteAsync = async { isFavoriteUseCase.isMovieFavorite(mediaId) }
                    val rating = ratingAsync.await()
                    val watched = watchedAsync.await()
                    val favorite = favoriteAsync.await()
                    userRatingState.update {
                        it.copy(rating = rating, watched = watched, favorite = favorite)
                    }
                }
                userDataLoaded = true
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading user rating data")
                }
            }
        }
    }

    fun loadWatched() {
        scope.launch {
            if (!userDataLoaded || !sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val watched = isWatchedUseCase.isMovieWatched(movieId)
                userRatingState.update { it.copy(watched = watched) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading watched status")
                }
            }
        }
    }

    fun toggleFavorite() {
        scope.launch {
            val details = currentMovie() ?: return@launch
            if (!sessionManager.isAuthenticated() || userRatingState.value.favoriteLoading) {
                return@launch
            }
            val favorite = !userRatingState.value.favorite
            try {
                userRatingState.update { it.copy(favorite = favorite, favoriteLoading = true) }
                changeFavoriteUseCase.changeMovieFavorite(details, favorite)
                userRatingState.update { it.copy(favoriteLoading = false) }
                onMessage(
                    DynamicStringResource(
                        if (favorite) R.string.text_info_favorites_added else R.string.text_info_favorites_removed,
                    ),
                )
            } catch (error: ListItemLimitException) {
                userRatingState.update { it.copy(favorite = !favorite, favoriteLoading = false) }
                onMessage(error.toStringResource())
            } catch (error: Exception) {
                error.rethrowCancellation {
                    userRatingState.update { it.copy(favorite = !favorite, favoriteLoading = false) }
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e(error, "Error changing favorite")
                }
            }
        }
    }

    fun changeRating(rating: Int?) {
        scope.launch {
            if (!sessionManager.isAuthenticated() || userRatingState.value.loading) {
                return@launch
            }
            val previousRating = userRatingState.value.rating
            try {
                userRatingState.update { it.copy(rating = rating, loading = true) }
                changeRatingUseCase.changeRating(
                    mediaId = movieId,
                    mediaType = MediaType.Movie,
                    rating = rating,
                )
                userRatingState.update { it.copy(loading = false) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    userRatingState.update { it.copy(rating = previousRating, loading = false) }
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e(error, "Error changing rating")
                }
            }
        }
    }

    class Factory(
        private val getUserRatingUseCase: GetUserRatingUseCase,
        private val changeRatingUseCase: ChangeRatingUseCase,
        private val isWatchedUseCase: IsWatchedUseCase,
        private val isFavoriteUseCase: IsFavoriteUseCase,
        private val changeFavoriteUseCase: ChangeFavoriteUseCase,
        private val sessionManager: SessionManager,
    ) {
        fun create(
            scope: CoroutineScope,
            movieId: TraktId,
            onMessage: (StringResource) -> Unit,
            currentMovie: () -> Movie?,
        ): MovieUserRatingDelegate {
            return MovieUserRatingDelegate(
                getUserRatingUseCase = getUserRatingUseCase,
                changeRatingUseCase = changeRatingUseCase,
                isWatchedUseCase = isWatchedUseCase,
                isFavoriteUseCase = isFavoriteUseCase,
                changeFavoriteUseCase = changeFavoriteUseCase,
                sessionManager = sessionManager,
                scope = scope,
                movieId = movieId,
                onMessage = onMessage,
                currentMovie = currentMovie,
            )
        }
    }
}
