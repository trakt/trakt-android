
package tv.trakt.trakt.app.core.details.show.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.details.show.ShowDetailsState.CollectionState
import tv.trakt.trakt.app.core.details.show.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.app.core.details.show.usecases.collection.ChangeWatchlistUseCase
import tv.trakt.trakt.app.core.details.show.usecases.collection.GetCollectionUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.StaticStringResource
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.resources.R

internal class ShowCollectionDelegate private constructor(
    private val getCollectionUseCase: GetCollectionUseCase,
    private val historyUseCase: ChangeHistoryUseCase,
    private val watchlistUseCase: ChangeWatchlistUseCase,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val loadUserWatchlistUseCase: LoadUserWatchlistUseCase,
    private val dataChanges: DataChanges,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope,
    private val showId: TraktId,
    private val onMessage: (StringResource) -> Unit,
    private val currentShow: () -> Show?,
) {
    private val collectionState = MutableStateFlow(CollectionState())

    val collection = collectionState.asStateFlow()

    fun load() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                collectionState.update {
                    it.copy(
                        isWatchedLoading = true,
                        isWatchlistLoading = true,
                    )
                }

                coroutineScope {
                    val show = checkNotNull(currentShow()) {
                        "Show details must be loaded before loading collection"
                    }

                    val watchedAsync = async { getCollectionUseCase.getWatchedShow(show) }
                    val watchlistAsync = async { getCollectionUseCase.getWatchlistShow(showId) }

                    val watched = watchedAsync.await()
                    collectionState.update {
                        it.copy(
                            isWatchedLoading = false,
                            isWatched = watched != null,
                            episodesPlays = watched?.episodesPlays ?: 0,
                            episodesPlaysWithoutSpecials = watched?.episodesPlaysWithoutSpecials ?: 0,
                            episodesAiredCount = watched?.episodesAired ?: 0,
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
                    Timber.e("Error loading collection: %s", error.message)
                    collectionState.update { CollectionState() }
                }
            }
        }
    }

    fun toggleHistory(customDate: DateSelectionResult? = null) {
        scope.launch {
            if (!sessionManager.isAuthenticated() || collectionState.value.isWatchedLoading) {
                return@launch
            }
            try {
                collectionState.update { it.copy(isWatchedLoading = true) }

                val watched = historyUseCase.addToHistory(
                    showId = showId,
                    episodesPlays = collectionState.value.episodesPlays,
                    episodesPlaysWithoutSpecials = collectionState.value.episodesPlaysWithoutSpecials,
                    episodesAiredCount = collectionState.value.episodesAiredCount,
                    customDate = customDate,
                )

                loadUserProgressUseCase.loadShowsProgress()
                dataChanges.notify(Kind.History, Kind.Progress)

                collectionState.update {
                    it.copy(
                        isWatchlist = false,
                        isWatched = true,
                        isWatchedLoading = false,
                        episodesPlays = watched.episodesPlays,
                        episodesPlaysWithoutSpecials = watched.episodesPlaysWithoutSpecials,
                        episodesAiredCount = it.episodesAiredCount,
                    )
                }

                onMessage(DynamicStringResource(R.string.text_info_history_added))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e("Error toggling history: %s", error.message)
                }
            }
        }
    }

    fun removeAllFromHistory() {
        scope.launch {
            if (!sessionManager.isAuthenticated() || collectionState.value.isWatchedLoading) {
                return@launch
            }
            try {
                collectionState.update { it.copy(isWatchedLoading = true) }

                historyUseCase.removeFromHistory(showId)

                loadUserProgressUseCase.loadShowsProgress()
                dataChanges.notify(Kind.History, Kind.Progress)

                collectionState.update {
                    it.copy(
                        isWatched = false,
                        isWatchedLoading = false,
                        episodesPlays = 0,
                    )
                }

                onMessage(DynamicStringResource(R.string.text_info_history_removed))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e("Error removing show history: %s", error.message)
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
                    watchlistUseCase.removeFromWatchlist(showId)
                    collectionState.update {
                        it.copy(isWatchlist = false, isWatchlistLoading = false)
                    }
                    onMessage(DynamicStringResource(R.string.text_info_watchlist_removed))
                } else {
                    watchlistUseCase.addToWatchlist(showId)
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
        private val historyUseCase: ChangeHistoryUseCase,
        private val watchlistUseCase: ChangeWatchlistUseCase,
        private val loadUserProgressUseCase: LoadUserProgressUseCase,
        private val loadUserWatchlistUseCase: LoadUserWatchlistUseCase,
        private val dataChanges: DataChanges,
        private val sessionManager: SessionManager,
    ) {
        fun create(
            scope: CoroutineScope,
            showId: TraktId,
            onMessage: (StringResource) -> Unit,
            currentShow: () -> Show?,
        ): ShowCollectionDelegate {
            return ShowCollectionDelegate(
                getCollectionUseCase = getCollectionUseCase,
                historyUseCase = historyUseCase,
                watchlistUseCase = watchlistUseCase,
                loadUserProgressUseCase = loadUserProgressUseCase,
                loadUserWatchlistUseCase = loadUserWatchlistUseCase,
                dataChanges = dataChanges,
                sessionManager = sessionManager,
                scope = scope,
                showId = showId,
                onMessage = onMessage,
                currentShow = currentShow,
            )
        }
    }
}
