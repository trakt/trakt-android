
package tv.trakt.trakt.core.summary.movies.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.favorites.usecases.UpdateMovieFavoritesUseCase
import tv.trakt.trakt.common.core.lists.usecases.ListItemLimitException
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserFavoritesUseCase
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.errors.GlobalErrorsManager
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType.Movie
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase
import tv.trakt.trakt.core.summary.movies.MovieDetailsState.UserRatingsState
import tv.trakt.trakt.core.summary.ui.RATE_NOW_SOURCE
import tv.trakt.trakt.resources.R
import kotlin.time.Duration.Companion.milliseconds

internal class MovieUserRatingDelegate private constructor(
    private val sessionManager: SessionManager,
    private val loadRatingUseCase: LoadUserRatingsUseCase,
    private val loadFavoritesUseCase: LoadUserFavoritesUseCase,
    private val updateMovieFavoritesUseCase: UpdateMovieFavoritesUseCase,
    private val scheduleRatingUseCase: ScheduleRatingUseCase,
    private val errorsManager: GlobalErrorsManager,
    private val analytics: Analytics,
    private val scope: CoroutineScope,
    private val movieId: TraktId,
    private val origin: ChangeOrigin,
    private val onInfo: (StringResource) -> Unit,
    private val onError: (Exception) -> Unit,
    private val onFavoriteAdded: () -> Unit,
) {
    private val userRatingState = MutableStateFlow<UserRatingsState?>(null)
    private val loadingFavoriteState = MutableStateFlow<LoadingState>(LoadingState.Idle)

    private var ratingJob: Job? = null

    val userRating = userRatingState.asStateFlow()
    val loadingFavorite = loadingFavoriteState.asStateFlow()

    fun load() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                userRatingState.update {
                    UserRatingsState(
                        loading = Loading,
                    )
                }

                if (!loadRatingUseCase.isMoviesLoaded()) {
                    loadRatingUseCase.loadMovies()
                }

                val userRating = loadRatingUseCase.loadLocalMovies()[movieId] ?: UserRating(
                    mediaId = movieId,
                    mediaType = Movie,
                    rating = 0,
                )

                userRatingState.update {
                    UserRatingsState(
                        rating = userRating.copy(favorite = isFavorite()),
                        loading = Done,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }

            loadFavorite()
        }
    }

    private suspend fun loadFavorite() {
        if (loadFavoritesUseCase.isMoviesLoaded()) {
            return
        }
        try {
            loadingFavoriteState.update { Loading }
            loadFavoritesUseCase.loadMovies()

            val favorite = isFavorite()
            userRatingState.update { state ->
                state?.copy(
                    rating = state.rating?.copy(favorite = favorite),
                )
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        } finally {
            loadingFavoriteState.update { Done }
        }
    }

    private suspend fun isFavorite(): Boolean {
        return loadFavoritesUseCase.loadLocalMovies()
            .any { it.movie.ids.trakt == movieId }
    }

    fun refresh() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val rating = loadRatingUseCase.loadLocalMovies()[movieId]?.rating ?: 0
                userRatingState.update { state ->
                    state?.copy(
                        rating = state.rating?.copy(rating = rating) ?: UserRating(
                            mediaId = movieId,
                            mediaType = Movie,
                            rating = rating,
                        ),
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun toggleFavorite(
        movie: Movie?,
        add: Boolean,
    ) {
        if (movie == null ||
            loadingFavoriteState.value.isLoading
        ) {
            return
        }

        when {
            add -> addToFavorites(movie)
            else -> removeFromFavorites()
        }
    }

    private fun addToFavorites(movie: Movie) {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                loadingFavoriteState.update { Loading }

                delay(300.milliseconds) // Small delay to allow UI to settle.
                updateMovieFavoritesUseCase.addToFavorites(movie)

                userRatingState.update {
                    it?.copy(
                        rating = it.rating?.copy(
                            favorite = true,
                        ),
                    ) ?: UserRatingsState(
                        rating = UserRating(
                            mediaId = movieId,
                            mediaType = Movie,
                            rating = 0,
                            favorite = true,
                        ),
                    )
                }

                analytics.ratings.logFavoriteAdd(
                    mediaType = "movie",
                )
                onFavoriteAdded()
            } catch (error: ListItemLimitException) {
                errorsManager.tryEmit(error)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingFavoriteState.update { Done }
            }
        }
    }

    private fun removeFromFavorites() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                loadingFavoriteState.update { Loading }

                delay(300.milliseconds) // Small delay to allow UI to settle.
                updateMovieFavoritesUseCase.removeFromFavorites(movieId)

                userRatingState.update {
                    it?.copy(
                        rating = it.rating?.copy(
                            favorite = false,
                        ),
                    ) ?: UserRatingsState(
                        rating = UserRating(
                            mediaId = movieId,
                            mediaType = Movie,
                            rating = 0,
                            favorite = false,
                        ),
                    )
                }

                analytics.ratings.logFavoriteRemove(
                    mediaType = "movie",
                    source = "movie_details",
                )
                onInfo(DynamicStringResource(R.string.text_info_favorites_removed))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingFavoriteState.update { Done }
            }
        }
    }

    fun addRating(newRating: Int) {
        ratingJob?.cancel()
        ratingJob = scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            val currentRating = userRatingState.value?.rating?.rating
            if (currentRating == newRating) {
                Timber.d("Rating is already %s, skipping update", newRating)
                return@launch
            }

            userRatingState.update {
                UserRatingsState(
                    rating = UserRating(
                        mediaId = movieId,
                        mediaType = Movie,
                        rating = newRating,
                        favorite = it?.rating?.favorite == true,
                    ),
                    loading = Done,
                )
            }

            scheduleRatingUseCase.schedule(
                mediaId = movieId,
                mediaType = Movie,
                rating = newRating,
                origin = origin,
                source = RATE_NOW_SOURCE,
            )
        }
    }

    fun removeRating() {
        ratingJob?.cancel()
        ratingJob = scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            if (userRatingState.value?.rating?.rating == 0) {
                Timber.d("Rating is already 0, skipping removal")
                return@launch
            }

            userRatingState.update {
                UserRatingsState(
                    rating = UserRating(
                        mediaId = movieId,
                        mediaType = Movie,
                        rating = 0,
                        favorite = it?.rating?.favorite == true,
                    ),
                    loading = Done,
                )
            }

            scheduleRatingUseCase.schedule(
                mediaId = movieId,
                mediaType = Movie,
                rating = 0, // A rating of 0 indicates removal of rating
                origin = origin,
                source = RATE_NOW_SOURCE,
            )
        }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val loadRatingUseCase: LoadUserRatingsUseCase,
        private val loadFavoritesUseCase: LoadUserFavoritesUseCase,
        private val updateMovieFavoritesUseCase: UpdateMovieFavoritesUseCase,
        private val scheduleRatingUseCase: ScheduleRatingUseCase,
        private val errorsManager: GlobalErrorsManager,
        private val analytics: Analytics,
    ) {
        fun create(
            scope: CoroutineScope,
            movieId: TraktId,
            origin: ChangeOrigin,
            onInfo: (StringResource) -> Unit,
            onError: (Exception) -> Unit,
            onFavoriteAdded: () -> Unit,
        ): MovieUserRatingDelegate {
            return MovieUserRatingDelegate(
                sessionManager = sessionManager,
                loadRatingUseCase = loadRatingUseCase,
                loadFavoritesUseCase = loadFavoritesUseCase,
                updateMovieFavoritesUseCase = updateMovieFavoritesUseCase,
                scheduleRatingUseCase = scheduleRatingUseCase,
                errorsManager = errorsManager,
                analytics = analytics,
                scope = scope,
                movieId = movieId,
                origin = origin,
                onInfo = onInfo,
                onError = onError,
                onFavoriteAdded = onFavoriteAdded,
            )
        }
    }
}
