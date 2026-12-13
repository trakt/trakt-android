
package tv.trakt.trakt.core.summary.movies.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserListsUseCase
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.data.local.UserWatchlistLocalSource
import tv.trakt.trakt.common.data.local.UserWatchlistMinimalLocalSource
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.firebase.inappreview.RequestAppReviewUseCase
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.errors.GlobalErrorsManager
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.MediaType.Movie
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.summary.movies.MovieDetailsState
import tv.trakt.trakt.core.sync.usecases.UpdateMovieHistoryUseCase
import tv.trakt.trakt.core.sync.usecases.UpdateMovieWatchlistUseCase
import tv.trakt.trakt.resources.R

internal class MovieProgressDelegate private constructor(
    private val sessionManager: SessionManager,
    private val loadProgressUseCase: LoadUserProgressUseCase,
    private val loadWatchlistUseCase: LoadUserWatchlistUseCase,
    private val loadListsUseCase: LoadUserListsUseCase,
    private val updateMovieHistoryUseCase: UpdateMovieHistoryUseCase,
    private val updateMovieWatchlistUseCase: UpdateMovieWatchlistUseCase,
    private val appReviewUseCase: RequestAppReviewUseCase,
    private val userWatchlistLocalSource: UserWatchlistLocalSource,
    private val userWatchlistMinLocalSource: UserWatchlistMinimalLocalSource,
    private val dataChanges: DataChanges,
    private val checkInManager: CheckInManager,
    private val errorsManager: GlobalErrorsManager,
    private val analytics: Analytics,
    private val scope: CoroutineScope,
    private val movieId: TraktId,
    private val origin: ChangeOrigin,
    private val onInfo: (StringResource) -> Unit,
    private val onWatchlistAdded: () -> Unit,
    private val onError: (Exception) -> Unit,
) {
    private val progressState = MutableStateFlow<MovieDetailsState.ProgressState?>(null)
    private val loadingProgressState = MutableStateFlow<LoadingState>(LoadingState.Idle)
    private val loadingListsState = MutableStateFlow<LoadingState>(LoadingState.Idle)

    val progress = progressState.asStateFlow()
    val loadingProgress = loadingProgressState.asStateFlow()
    val loadingLists = loadingListsState.asStateFlow()

    fun load(force: Boolean = false) {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingProgressState.update { Loading }
                loadingListsState.update { Loading }

                coroutineScope {
                    val progressAsync = async {
                        if (force || !loadProgressUseCase.isMoviesLoaded()) {
                            loadProgressUseCase.loadMoviesProgress()
                        }
                    }
                    val watchlistAsync = async {
                        if (force || !loadWatchlistUseCase.isMoviesLoaded()) {
                            loadWatchlistUseCase.loadWatchlist()
                        }
                    }
                    val listsAsync = async {
                        if (!loadListsUseCase.isLoaded()) {
                            loadListsUseCase.loadLists()
                        }
                    }
                    progressAsync.await()
                    watchlistAsync.await()
                    listsAsync.await()
                }

                coroutineScope {
                    val progressAsync = async {
                        loadProgressUseCase.loadLocalMovies()
                            .firstOrNull {
                                it.movie.ids.trakt == movieId
                            }
                    }

                    val watchlistAsync = async { loadWatchlistUseCase.loadLocalMovies() }
                    val listsAsync = async { loadListsUseCase.loadLocalLists() }

                    val progress = progressAsync.await()
                    val watchlist = watchlistAsync.await()
                    val lists = listsAsync.await()

                    progressState.update {
                        MovieDetailsState.ProgressState(
                            plays = progress?.plays?.size ?: 0,
                            inWatchlist = watchlist.contains(movieId),
                            inLists = lists.isNotEmpty(),
                        )
                    }
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
                loadingListsState.update { Done }
            }
        }
    }

    fun addToCheckIn() {
        if (loadingProgressState.value.isLoading ||
            loadingListsState.value.isLoading
        ) {
            return
        }

        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                loadingProgressState.update { Loading }

                checkInManager.startMovie(
                    movieId = movieId,
                    origin = origin,
                )

                loadProgressUseCase.loadMoviesProgress()

                userWatchlistLocalSource.removeMovies(ids = setOf(movieId))
                userWatchlistMinLocalSource.removeMovies(ids = setOf(movieId))

                dataChanges.notify(Kind.Watchlist)
                dataChanges.notify(Kind.History, origin = origin)

                progressState.update {
                    it?.copy(
                        plays = it.plays + 1,
                        inWatchlist = false,
                    )
                }

                analytics.progress.logAddWatchedMedia(
                    mediaType = "movie",
                    source = "movie_details",
                    date = "checkin",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
            }
        }
    }

    fun addToWatched(customDate: DateSelectionResult? = null) {
        if (loadingProgressState.value.isLoading ||
            loadingListsState.value.isLoading
        ) {
            return
        }

        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                loadingProgressState.update { Loading }

                val response = updateMovieHistoryUseCase.addToWatched(
                    movieId = movieId,
                    customDate = customDate,
                    origin = origin,
                )

                if (response.added.movies != 0) {
                    progressState.update {
                        it?.copy(
                            plays = it.plays + 1,
                            inWatchlist = false,
                        )
                    }
                    onInfo(DynamicStringResource(R.string.text_info_history_added))
                }

                analytics.progress.logAddWatchedMedia(
                    mediaType = "movie",
                    source = "movie_details",
                    date = customDate?.analyticsStrings,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
            }
        }
    }

    fun removeFromWatched() {
        if (loadingProgressState.value.isLoading ||
            loadingListsState.value.isLoading
        ) {
            return
        }

        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingProgressState.update { Loading }

                updateMovieHistoryUseCase.removeAllFromHistory(
                    movieId = movieId,
                    origin = origin,
                )

                progressState.update {
                    it?.copy(
                        plays = 0,
                    )
                }

                onInfo(DynamicStringResource(R.string.text_info_history_removed))
                analytics.progress.logRemoveWatchedMedia(
                    mediaType = "movie",
                    source = "movie_details",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
            }
        }
    }

    fun toggleWatchlist(movie: Movie) {
        if (loadingProgressState.value.isLoading ||
            loadingListsState.value.isLoading
        ) {
            return
        }

        if (progressState.value?.inWatchlist == true) {
            removeFromWatchlist()
        } else {
            addToWatchlist(movie)
        }
    }

    private fun addToWatchlist(movie: Movie) {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingListsState.update { Loading }

                updateMovieWatchlistUseCase.addToWatchlist(movie)

                progressState.update {
                    it?.copy(
                        inWatchlist = true,
                    )
                }

                appReviewUseCase.incrementCount()
                analytics.progress.logAddWatchlistMedia(
                    mediaType = "movie",
                    source = "movie_details",
                )

                onWatchlistAdded()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (!errorsManager.tryEmitVipLimit(error)) {
                        onError(error)
                        Timber.recordError(error)
                    }
                }
            } finally {
                loadingListsState.update { Done }
            }
        }
    }

    private fun removeFromWatchlist() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingListsState.update { Loading }

                updateMovieWatchlistUseCase.removeFromWatchlist(movieId)

                refreshLists()

                onInfo(DynamicStringResource(R.string.text_info_watchlist_removed))
                analytics.progress.logRemoveWatchlistMedia(
                    mediaType = "movie",
                    source = "movie_details",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingListsState.update { Done }
            }
        }
    }

    suspend fun refreshLists() {
        try {
            coroutineScope {
                val watchlistAsync = async {
                    if (!loadWatchlistUseCase.isMoviesLoaded()) {
                        loadWatchlistUseCase.loadWatchlist()
                    }
                    loadWatchlistUseCase.loadLocalMovies()
                }
                val listsAsync = async {
                    if (!loadListsUseCase.isLoaded()) {
                        loadListsUseCase.loadLists()
                    }
                    loadListsUseCase.loadLocalLists()
                }

                val watchlist = watchlistAsync.await()
                val lists = listsAsync.await()

                progressState.update {
                    it?.copy(
                        inWatchlist = watchlist.contains(movieId),
                        inLists = lists.isNotEmpty(),
                    )
                }
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                onError(error)
                Timber.recordError(error)
            }
        }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val loadProgressUseCase: LoadUserProgressUseCase,
        private val loadWatchlistUseCase: LoadUserWatchlistUseCase,
        private val loadListsUseCase: LoadUserListsUseCase,
        private val updateMovieHistoryUseCase: UpdateMovieHistoryUseCase,
        private val updateMovieWatchlistUseCase: UpdateMovieWatchlistUseCase,
        private val appReviewUseCase: RequestAppReviewUseCase,
        private val userWatchlistLocalSource: UserWatchlistLocalSource,
        private val userWatchlistMinLocalSource: UserWatchlistMinimalLocalSource,
        private val dataChanges: DataChanges,
        private val checkInManager: CheckInManager,
        private val errorsManager: GlobalErrorsManager,
        private val analytics: Analytics,
    ) {
        fun create(
            scope: CoroutineScope,
            movieId: TraktId,
            origin: ChangeOrigin,
            onInfo: (StringResource) -> Unit,
            onWatchlistAdded: () -> Unit,
            onError: (Exception) -> Unit,
        ): MovieProgressDelegate {
            return MovieProgressDelegate(
                sessionManager = sessionManager,
                loadProgressUseCase = loadProgressUseCase,
                loadWatchlistUseCase = loadWatchlistUseCase,
                loadListsUseCase = loadListsUseCase,
                updateMovieHistoryUseCase = updateMovieHistoryUseCase,
                updateMovieWatchlistUseCase = updateMovieWatchlistUseCase,
                appReviewUseCase = appReviewUseCase,
                userWatchlistLocalSource = userWatchlistLocalSource,
                userWatchlistMinLocalSource = userWatchlistMinLocalSource,
                dataChanges = dataChanges,
                checkInManager = checkInManager,
                errorsManager = errorsManager,
                analytics = analytics,
                scope = scope,
                movieId = movieId,
                origin = origin,
                onInfo = onInfo,
                onWatchlistAdded = onWatchlistAdded,
                onError = onError,
            )
        }
    }
}
