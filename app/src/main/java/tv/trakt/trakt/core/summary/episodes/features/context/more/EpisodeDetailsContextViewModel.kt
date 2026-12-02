package tv.trakt.trakt.core.summary.episodes.features.context.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.streamings.model.StreamingsRequest
import tv.trakt.trakt.common.core.streamings.usecase.GetPriorityStreamingUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.streamings.StreamingService

@Suppress("UNCHECKED_CAST")
internal class EpisodeDetailsContextViewModel(
    private val show: Show,
    private val episode: Episode,
    private val sessionManager: SessionManager,
    private val getStreamingsUseCase: GetPriorityStreamingUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = EpisodeDetailsContextState()

    private val streamingsState = MutableStateFlow(initialState.streamings)
    private val userState = MutableStateFlow(initialState.user)
    private val errorState = MutableStateFlow(initialState.error)

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val user = sessionManager.getProfile()
                .also { user ->
                    userState.update { user }
                }

            if (user == null) {
                streamingsState.update {
                    it.copy(
                        service = null,
                        noServices = true,
                    )
                }
                return@launch
            }

            try {
                streamingsState.update { it.copy(loading = true) }

                val streamingService = getStreamingsUseCase.getStreamingService(
                    user = user,
                    request = StreamingsRequest(
                        mediaType = MediaType.Episode,
                        mediaId = show.ids.trakt,
                        seasonEpisode = episode.seasonEpisode,
                    ),
                )

                streamingsState.update {
                    it.copy(
                        slug = show.ids.slug,
                        service = streamingService.streamingService,
                        noServices = streamingService.noServices,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                }
            } finally {
                streamingsState.update { it.copy(loading = false) }
            }
        }
    }

    fun logStreamOn(service: StreamingService) {
        analytics.playback.logStreamOn(service.source)
    }

    val state: StateFlow<EpisodeDetailsContextState> = combine(
        userState,
        streamingsState,
        errorState,
    ) { state ->
        EpisodeDetailsContextState(
            user = state[0] as User?,
            streamings = state[1] as EpisodeDetailsContextState.StreamingsState,
            error = state[2] as Exception?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
