package tv.trakt.trakt.core.summary.shows.delegates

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
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserListsUseCase
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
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
import tv.trakt.trakt.common.model.MediaType.Show
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.summary.shows.ShowDetailsState
import tv.trakt.trakt.core.sync.usecases.UpdateShowHistoryUseCase
import tv.trakt.trakt.core.sync.usecases.UpdateShowWatchlistUseCase
import tv.trakt.trakt.resources.R

internal class ShowProgressDelegate private constructor(
    private val loadProgressUseCase: LoadUserProgressUseCase,
    private val loadWatchlistUseCase: LoadUserWatchlistUseCase,
    private val loadListsUseCase: LoadUserListsUseCase,
    private val updateShowHistoryUseCase: UpdateShowHistoryUseCase,
    private val updateShowWatchlistUseCase: UpdateShowWatchlistUseCase,
    private val appReviewUseCase: RequestAppReviewUseCase,
    private val sessionManager: SessionManager,
    private val errorsManager: GlobalErrorsManager,
    private val analytics: Analytics,
    private val scope: CoroutineScope,
    private val showId: TraktId,
    private val origin: ChangeOrigin,
    private val onInfo: (StringResource) -> Unit,
    private val onWatchlistAdded: () -> Unit,
    private val onError: (Exception) -> Unit,
    private val currentShow: () -> Show?,
) {
    private val progressState = MutableStateFlow<ShowDetailsState.ProgressState?>(null)
    private val loadingProgressState = MutableStateFlow<LoadingState>(LoadingState.Idle)
    private val loadingListsState = MutableStateFlow<LoadingState>(LoadingState.Idle)

    val progress = progressState.asStateFlow()
    val loadingProgress = loadingProgressState.asStateFlow()
    val loadingLists = loadingListsState.asStateFlow()

    fun setAired(aired: Int) {
        progressState.update { it?.copy(aired = aired) }
    }

    fun load(ignoreErrors: Boolean = false) {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingProgressState.update { Loading }
                loadingListsState.update { Loading }

                coroutineScope {
                    val progressAsync = async {
                        if (!loadProgressUseCase.isShowsLoaded()) {
                            loadProgressUseCase.loadShowsProgress()
                        }
                    }

                    val watchlistAsync = async {
                        if (!loadWatchlistUseCase.isShowsLoaded()) {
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
                        loadProgressUseCase.loadLocalShows()
                            .firstOrNull {
                                it.showId == showId
                            }
                    }

                    val watchlistAsync = async { loadWatchlistUseCase.loadLocalShows() }
                    val listsAsync = async { loadListsUseCase.loadLocalLists() }

                    val progress = progressAsync.await()
                    val watchlist = watchlistAsync.await()
                    val lists = listsAsync.await()

                    progressState.update {
                        ShowDetailsState.ProgressState(
                            aired = currentShow()?.airedEpisodes ?: 0,
                            plays = progress?.plays,
                            playsWithoutSpecials = progress?.playsWithoutSpecials,
                            playsDistinctWithoutSpecials = progress?.playsDistinctWithoutSpecials,
                            inWatchlist = watchlist.contains(showId),
                            inLists = lists.isNotEmpty(),
                            watchedEpisodes = progress?.watchedEpisodesWithoutSpecials ?: 0,
                        )
                    }
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (!ignoreErrors) {
                        onError(error)
                    }
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
                loadingListsState.update { Done }
            }
        }
    }

    fun addToWatched(
        watchAgain: Boolean,
        customDate: DateSelectionResult? = null,
    ) {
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

                updateShowHistoryUseCase.addToWatched(
                    showId = showId,
                    customDate = customDate,
                    watchAgain = watchAgain,
                    origin = origin,
                )
                val progress = loadProgressUseCase.loadLocalShows()
                    .firstOrNull {
                        it.showId == showId
                    }

                progressState.update {
                    it?.copy(
                        aired = currentShow()?.airedEpisodes ?: 0,
                        plays = progress?.plays,
                        playsWithoutSpecials = progress?.playsWithoutSpecials,
                        playsDistinctWithoutSpecials = progress?.playsDistinctWithoutSpecials,
                        inWatchlist = false,
                        watchedEpisodes = progress?.watchedEpisodesWithoutSpecials ?: 0,
                    )
                }

                onInfo(DynamicStringResource(R.string.text_info_history_added))
                analytics.progress.logAddWatchedMedia(
                    mediaType = "show",
                    source = "show_details",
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

                updateShowHistoryUseCase.removeAllFromHistory(
                    showId = showId,
                    origin = origin,
                )

                progressState.update {
                    it?.copy(
                        plays = 0,
                        playsWithoutSpecials = 0,
                        watchedEpisodes = 0,
                    )
                }

                onInfo(DynamicStringResource(R.string.text_info_history_removed))
                analytics.progress.logRemoveWatchedMedia(
                    mediaType = "show",
                    source = "show_details",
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

    fun toggleWatchlist(show: Show) {
        if (loadingProgressState.value.isLoading ||
            loadingListsState.value.isLoading
        ) {
            return
        }

        if (progressState.value?.inWatchlist == true) {
            removeFromWatchlist()
        } else {
            addToWatchlist(show)
        }
    }

    private fun addToWatchlist(show: Show) {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingListsState.update { Loading }

                updateShowWatchlistUseCase.addToWatchlist(show)

                progressState.update {
                    it?.copy(
                        inWatchlist = true,
                    )
                }

                onWatchlistAdded()
                appReviewUseCase.incrementCount()
                analytics.progress.logAddWatchlistMedia(
                    mediaType = "show",
                    source = "show_details",
                )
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

                updateShowWatchlistUseCase.removeFromWatchlist(showId)

                refreshLists()

                onInfo(DynamicStringResource(R.string.text_info_watchlist_removed))
                analytics.progress.logRemoveWatchlistMedia(
                    mediaType = "show",
                    source = "show_details",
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
                    if (!loadWatchlistUseCase.isShowsLoaded()) {
                        loadWatchlistUseCase.loadWatchlist()
                    }
                    loadWatchlistUseCase.loadLocalShows()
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
                        inWatchlist = watchlist.contains(showId),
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
        private val loadProgressUseCase: LoadUserProgressUseCase,
        private val loadWatchlistUseCase: LoadUserWatchlistUseCase,
        private val loadListsUseCase: LoadUserListsUseCase,
        private val updateShowHistoryUseCase: UpdateShowHistoryUseCase,
        private val updateShowWatchlistUseCase: UpdateShowWatchlistUseCase,
        private val appReviewUseCase: RequestAppReviewUseCase,
        private val sessionManager: SessionManager,
        private val errorsManager: GlobalErrorsManager,
        private val analytics: Analytics,
    ) {
        fun create(
            scope: CoroutineScope,
            showId: TraktId,
            origin: ChangeOrigin,
            onInfo: (StringResource) -> Unit,
            onWatchlistAdded: () -> Unit,
            onError: (Exception) -> Unit,
            currentShow: () -> Show?,
        ): ShowProgressDelegate {
            return ShowProgressDelegate(
                loadProgressUseCase = loadProgressUseCase,
                loadWatchlistUseCase = loadWatchlistUseCase,
                loadListsUseCase = loadListsUseCase,
                updateShowHistoryUseCase = updateShowHistoryUseCase,
                updateShowWatchlistUseCase = updateShowWatchlistUseCase,
                appReviewUseCase = appReviewUseCase,
                sessionManager = sessionManager,
                errorsManager = errorsManager,
                analytics = analytics,
                scope = scope,
                showId = showId,
                origin = origin,
                onInfo = onInfo,
                onWatchlistAdded = onWatchlistAdded,
                onError = onError,
                currentShow = currentShow,
            )
        }
    }
}
