
package tv.trakt.trakt.app.core.details.episode.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.details.episode.EpisodeDetailsState.HistoryState
import tv.trakt.trakt.app.core.details.episode.usecases.GetEpisodeHistoryUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.StaticStringResource
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.nowUtc
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.resources.R

internal class EpisodeHistoryDelegate private constructor(
    private val sessionManager: SessionManager,
    private val getHistoryUseCase: GetEpisodeHistoryUseCase,
    private val changeHistoryUseCase: ChangeHistoryUseCase,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val dataChanges: DataChanges,
    private val scope: CoroutineScope,
    private val episodeId: TraktId,
    private val origin: ChangeOrigin,
    private val onMessage: (StringResource) -> Unit,
    private val requestReview: suspend () -> Unit,
) {
    private val historyState = MutableStateFlow(HistoryState())

    val history = historyState.asStateFlow()

    suspend fun load(episodeId: TraktId) {
        if (!sessionManager.isAuthenticated()) {
            return
        }

        try {
            historyState.update {
                HistoryState(
                    isLoading = true,
                    episodes = it.episodes,
                )
            }

            val episodes = getHistoryUseCase.getEpisodeHistory(episodeId, null)

            historyState.update {
                HistoryState(
                    isLoading = false,
                    episodes = episodes,
                )
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                onMessage(StaticStringResource(error.toString()))
                historyState.update { HistoryState() }
                Timber.e("Error loading history: %s", error.message)
            }
        }
    }

    fun addToHistory(customDate: DateSelectionResult? = null) {
        scope.launch {
            if (!sessionManager.isAuthenticated() || historyState.value.isLoading) {
                return@launch
            }
            try {
                historyState.update { it.copy(isLoading = true) }

                changeHistoryUseCase.addToHistory(episodeId, customDate)
                val episodes = getHistoryUseCase.getEpisodeHistory(episodeId, nowUtc())

                loadUserProgressUseCase.loadShowsProgress()
                dataChanges.notify(Kind.History, Kind.Progress, origin = origin)

                historyState.update {
                    it.copy(
                        isLoading = false,
                        episodes = episodes,
                    )
                }

                requestReview()
                onMessage(DynamicStringResource(R.string.text_info_history_added))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e("Error adding history: %s", error.message)
                }
            }
        }
    }

    fun removeFromHistory(episodePlayId: Long) {
        scope.launch {
            if (episodePlayId <= 0 || !sessionManager.isAuthenticated() || historyState.value.isLoading) {
                return@launch
            }
            try {
                historyState.update { it.copy(isLoading = true) }

                changeHistoryUseCase.removeFromHistory(episodePlayId)
                val episodes = getHistoryUseCase.getEpisodeHistory(episodeId, nowUtc())

                loadUserProgressUseCase.loadShowsProgress()
                dataChanges.notify(Kind.History, Kind.Progress, origin = origin)

                historyState.update {
                    it.copy(
                        isLoading = false,
                        episodes = episodes,
                    )
                }

                onMessage(DynamicStringResource(R.string.text_info_history_removed))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e("Error removing history: %s", error.message)
                }
            }
        }
    }

    fun removeAllFromHistory() {
        scope.launch {
            if (!sessionManager.isAuthenticated() || historyState.value.isLoading) {
                return@launch
            }
            try {
                historyState.update { it.copy(isLoading = true) }

                changeHistoryUseCase.removeEpisodeFromHistory(episodeId)
                val episodes = getHistoryUseCase.getEpisodeHistory(episodeId, nowUtc())

                loadUserProgressUseCase.loadShowsProgress()
                dataChanges.notify(Kind.History, Kind.Progress, origin = origin)

                historyState.update {
                    it.copy(
                        isLoading = false,
                        episodes = episodes,
                    )
                }

                onMessage(DynamicStringResource(R.string.text_info_history_removed))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e("Error removing all history: %s", error.message)
                }
            }
        }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val getHistoryUseCase: GetEpisodeHistoryUseCase,
        private val changeHistoryUseCase: ChangeHistoryUseCase,
        private val loadUserProgressUseCase: LoadUserProgressUseCase,
        private val dataChanges: DataChanges,
    ) {
        fun create(
            scope: CoroutineScope,
            episodeId: TraktId,
            origin: ChangeOrigin,
            onMessage: (StringResource) -> Unit,
            requestReview: suspend () -> Unit,
        ): EpisodeHistoryDelegate {
            return EpisodeHistoryDelegate(
                sessionManager = sessionManager,
                getHistoryUseCase = getHistoryUseCase,
                changeHistoryUseCase = changeHistoryUseCase,
                loadUserProgressUseCase = loadUserProgressUseCase,
                dataChanges = dataChanges,
                scope = scope,
                episodeId = episodeId,
                origin = origin,
                onMessage = onMessage,
                requestReview = requestReview,
            )
        }
    }
}
