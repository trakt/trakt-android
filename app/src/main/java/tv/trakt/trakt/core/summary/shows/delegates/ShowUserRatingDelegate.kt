package tv.trakt.trakt.core.summary.shows.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.favorites.usecases.UpdateShowFavoritesUseCase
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
import tv.trakt.trakt.common.model.MediaType.Show
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase
import tv.trakt.trakt.core.summary.shows.ShowDetailsState.UserRatingsState
import tv.trakt.trakt.core.summary.ui.RATE_NOW_SOURCE
import tv.trakt.trakt.resources.R
import kotlin.time.Duration.Companion.milliseconds

internal class ShowUserRatingDelegate private constructor(
    private val scheduleRatingUseCase: ScheduleRatingUseCase,
    private val loadRatingUseCase: LoadUserRatingsUseCase,
    private val loadFavoritesUseCase: LoadUserFavoritesUseCase,
    private val updateShowFavoritesUseCase: UpdateShowFavoritesUseCase,
    private val sessionManager: SessionManager,
    private val errorsManager: GlobalErrorsManager,
    private val analytics: Analytics,
    private val scope: CoroutineScope,
    private val showId: TraktId,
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

    fun refresh() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val rating = loadRatingUseCase.loadLocalShows()[showId]?.rating ?: 0
                userRatingState.update { state ->
                    state?.copy(
                        rating = state.rating?.copy(rating = rating) ?: UserRating(
                            mediaId = showId,
                            mediaType = Show,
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

                if (!loadRatingUseCase.isShowsLoaded()) {
                    loadRatingUseCase.loadShows()
                }

                val userRating = loadRatingUseCase.loadLocalShows()[showId] ?: UserRating(
                    mediaId = showId,
                    mediaType = Show,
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
        if (loadFavoritesUseCase.isShowsLoaded()) {
            return
        }
        try {
            loadingFavoriteState.update { Loading }
            loadFavoritesUseCase.loadShows()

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
        return loadFavoritesUseCase.loadLocalShows()
            .any { it.show.ids.trakt == showId }
    }

    fun toggleFavorite(
        show: Show?,
        add: Boolean,
    ) {
        if (show == null ||
            loadingFavoriteState.value.isLoading
        ) {
            return
        }

        when {
            add -> addToFavorites(show)
            else -> removeFromFavorites()
        }
    }

    private fun addToFavorites(show: Show) {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingFavoriteState.update { Loading }

                delay(300.milliseconds) // Small delay to allow UI to settle.
                updateShowFavoritesUseCase.addToFavorites(show)

                userRatingState.update {
                    it?.copy(
                        rating = it.rating?.copy(favorite = true),
                    ) ?: UserRatingsState(
                        rating = UserRating(
                            mediaId = showId,
                            mediaType = Show,
                            rating = 0,
                            favorite = true,
                        ),
                    )
                }

                analytics.ratings.logFavoriteAdd(mediaType = "show")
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
                updateShowFavoritesUseCase.removeFromFavorites(showId)

                userRatingState.update {
                    it?.copy(
                        rating = it.rating?.copy(favorite = false),
                    ) ?: UserRatingsState(
                        rating = UserRating(
                            mediaId = showId,
                            mediaType = Show,
                            rating = 0,
                            favorite = false,
                        ),
                    )
                }

                analytics.ratings.logFavoriteRemove(
                    mediaType = "show",
                    source = "show_details",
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
                        mediaId = showId,
                        mediaType = Show,
                        rating = newRating,
                        favorite = it?.rating?.favorite == true,
                    ),
                    loading = Done,
                )
            }

            scheduleRatingUseCase.schedule(
                mediaId = showId,
                mediaType = Show,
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
                        mediaId = showId,
                        mediaType = Show,
                        rating = 0,
                        favorite = it?.rating?.favorite == true,
                    ),
                    loading = Done,
                )
            }

            scheduleRatingUseCase.schedule(
                mediaId = showId,
                mediaType = Show,
                rating = 0, // A rating of 0 indicates removal of rating
                origin = origin,
                source = RATE_NOW_SOURCE,
            )
        }
    }

    class Factory(
        private val scheduleRatingUseCase: ScheduleRatingUseCase,
        private val loadRatingUseCase: LoadUserRatingsUseCase,
        private val loadFavoritesUseCase: LoadUserFavoritesUseCase,
        private val updateShowFavoritesUseCase: UpdateShowFavoritesUseCase,
        private val sessionManager: SessionManager,
        private val errorsManager: GlobalErrorsManager,
        private val analytics: Analytics,
    ) {
        fun create(
            scope: CoroutineScope,
            showId: TraktId,
            origin: ChangeOrigin,
            onInfo: (StringResource) -> Unit,
            onError: (Exception) -> Unit,
            onFavoriteAdded: () -> Unit,
        ): ShowUserRatingDelegate {
            return ShowUserRatingDelegate(
                scheduleRatingUseCase = scheduleRatingUseCase,
                loadRatingUseCase = loadRatingUseCase,
                loadFavoritesUseCase = loadFavoritesUseCase,
                updateShowFavoritesUseCase = updateShowFavoritesUseCase,
                sessionManager = sessionManager,
                errorsManager = errorsManager,
                analytics = analytics,
                scope = scope,
                showId = showId,
                origin = origin,
                onInfo = onInfo,
                onError = onError,
                onFavoriteAdded = onFavoriteAdded,
            )
        }
    }
}
