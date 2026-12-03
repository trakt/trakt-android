package tv.trakt.trakt.app.core.details.movie.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.details.movie.MovieDetailsState.CollectionState
import tv.trakt.trakt.app.core.details.movie.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.ChangeWatchlistUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.GetCollectionUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.StaticStringResource
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.resources.R

internal class MovieCollectionDelegate private constructor(
    private val getCollectionUseCase: GetCollectionUseCase,
    private val watchlistUseCase: ChangeWatchlistUseCase,
    private val historyUseCase: ChangeHistoryUseCase,
    private val dataChanges: DataChanges,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val loadUserWatchlistUseCase: LoadUserWatchlistUseCase,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope,
    private val movieId: TraktId,
    private val origin: ChangeOrigin,
    private val onMessage: (StringResource) -> Unit,
    private val requestReview: suspend () -> Unit,
) {
    private val collectionState = MutableStateFlow(CollectionState())

    val collection = collectionState.asStateFlow()

    suspend fun load(force: Boolean) {
        if (!sessionManager.isAuthenticated()) {
            return
        }

        try {
            collectionState.update {
                it.copy(
                    isHistoryLoading = true,
                    isWatchlistLoading = true,
                )
            }

            coroutineScope {
                val watchedAsync = async { getCollectionUseCase.getWatchedMovie(movieId, force) }
                val watchlistAsync = async { getCollectionUseCase.getWatchlistMovie(movieId, force) }

                val watched = watchedAsync.await()
                collectionState.update {
                    it.copy(
                        isHistoryLoading = false,
                        isHistory = watched != null,
                        historyCount = watched?.plays ?: 0,
                    )
                }

                val watchlist = watchlistAsync.await()
                collectionState.update {
                    it.copy(
                        isWatchlistLoading = false,
                        isWatchlist = watchlist != null,
                    )
                }
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                onMessage(StaticStringResource(error.toString()))
                collectionState.update { CollectionState() }
                Timber.e("Error loading history: %s", error.message)
            }
        }
    }

    fun addHistory(customDate: DateSelectionResult? = null) {
        scope.launch {
            if (!sessionManager.isAuthenticated() || collectionState.value.isHistoryLoading) {
                return@launch
            }
            try {
                collectionState.update { it.copy(isHistoryLoading = true) }

                historyUseCase.addToHistory(
                    movieId = movieId,
                    plays = collectionState.value.historyCount,
                    customDate = customDate,
                )
                loadUserProgressUseCase.loadMoviesProgress()
                dataChanges.notify(Kind.History, Kind.Progress, origin = origin)

                collectionState.update {
                    it.copy(
                        isWatchlist = false,
                        isHistory = true,
                        isHistoryLoading = false,
                        historyCount = it.historyCount + 1,
                    )
                }

                requestReview()
                onMessage(DynamicStringResource(R.string.text_info_history_added))
            } catch (e: Exception) {
                e.rethrowCancellation {
                    onMessage(StaticStringResource(e.toString()))
                    Timber.e("Error toggling history: %s", e.message)
                }
            }
        }
    }

    fun removeHistory() {
        scope.launch {
            if (!sessionManager.isAuthenticated() || collectionState.value.isHistoryLoading) {
                return@launch
            }
            try {
                collectionState.update { it.copy(isHistoryLoading = true) }

                historyUseCase.removeFromHistory(movieId)
                loadUserProgressUseCase.loadMoviesProgress()
                dataChanges.notify(Kind.History, Kind.Progress, origin = origin)

                collectionState.update {
                    it.copy(
                        isHistory = false,
                        isHistoryLoading = false,
                        historyCount = 0,
                    )
                }

                onMessage(DynamicStringResource(R.string.text_info_history_removed))
            } catch (e: Exception) {
                e.rethrowCancellation {
                    onMessage(StaticStringResource(e.toString()))
                    Timber.e("Error removing from history: %s", e.message)
                }
            }
        }
    }

    fun toggleWatchlist() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                collectionState.update { it.copy(isWatchlistLoading = true) }

                if (collectionState.value.isWatchlist) {
                    watchlistUseCase.removeFromWatchlist(movieId)
                    collectionState.update {
                        it.copy(isWatchlist = false, isWatchlistLoading = false)
                    }
                    onMessage(DynamicStringResource(R.string.text_info_watchlist_removed))
                } else {
                    watchlistUseCase.addToWatchlist(movieId)
                    collectionState.update {
                        it.copy(isWatchlist = true, isWatchlistLoading = false)
                    }
                    onMessage(DynamicStringResource(R.string.text_info_watchlist_added))
                }

                loadUserWatchlistUseCase.loadWatchlist()
                dataChanges.notify(Kind.Watchlist)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e("Error toggling watchlist: %s", error.message)
                }
            }
        }
    }

    class Factory(
        private val getCollectionUseCase: GetCollectionUseCase,
        private val watchlistUseCase: ChangeWatchlistUseCase,
        private val historyUseCase: ChangeHistoryUseCase,
        private val dataChanges: DataChanges,
        private val loadUserProgressUseCase: LoadUserProgressUseCase,
        private val loadUserWatchlistUseCase: LoadUserWatchlistUseCase,
        private val sessionManager: SessionManager,
    ) {
        fun create(
            scope: CoroutineScope,
            movieId: TraktId,
            origin: ChangeOrigin,
            onMessage: (StringResource) -> Unit,
            requestReview: suspend () -> Unit,
        ): MovieCollectionDelegate {
            return MovieCollectionDelegate(
                getCollectionUseCase = getCollectionUseCase,
                watchlistUseCase = watchlistUseCase,
                historyUseCase = historyUseCase,
                dataChanges = dataChanges,
                loadUserProgressUseCase = loadUserProgressUseCase,
                loadUserWatchlistUseCase = loadUserWatchlistUseCase,
                sessionManager = sessionManager,
                scope = scope,
                movieId = movieId,
                origin = origin,
                onMessage = onMessage,
                requestReview = requestReview,
            )
        }
    }
}
