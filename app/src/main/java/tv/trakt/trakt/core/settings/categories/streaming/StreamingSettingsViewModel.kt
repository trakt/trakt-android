package tv.trakt.trakt.core.settings.categories.streaming

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.core.settings.data.observeSettingsProfile
import tv.trakt.trakt.core.settings.usecases.GetStreamingSourcesByCountryUseCase
import tv.trakt.trakt.core.settings.usecases.UpdateUserSettingsUseCase

@Suppress("UNCHECKED_CAST")
internal class StreamingSettingsViewModel(
    private val sessionManager: SessionManager,
    private val getSourcesUseCase: GetStreamingSourcesByCountryUseCase,
    private val updateSettingsUseCase: UpdateUserSettingsUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = StreamingSettingsState()

    private val userState = MutableStateFlow(initialState.user)
    private val sourcesState = MutableStateFlow(initialState.sources)
    private val sourcesFailedState = MutableStateFlow(initialState.sourcesFailed)
    private val loadingState = MutableStateFlow(initialState.loading)

    init {
        loadUser()
        loadSources()

        analytics.logScreenView(
            screenName = "settings_streaming",
        )
    }

    private fun loadUser() {
        sessionManager.observeSettingsProfile()
            .onEach { user -> userState.update { user } }
            .launchIn(viewModelScope)
    }

    fun loadSources() {
        viewModelScope.launch {
            try {
                sourcesFailedState.update { false }
                sourcesState.update { getSourcesUseCase.getSources() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    sourcesFailedState.update { true }
                    Timber.recordError(error)
                }
            }
        }
    }

    fun updateCountry(country: String) {
        updateSettings {
            updateSettingsUseCase.updateStreamingCountry(country)
            analytics.logSettings("streaming_country")
        }
    }

    fun updateFavorites(slugs: Collection<String>) {
        val country = state.value.country
        updateSettings {
            updateSettingsUseCase.updateStreamingFavorites(
                slugs.map { "$country-$it" },
            )
            analytics.logSettings("streaming_favorites")
        }
    }

    private fun updateSettings(update: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                loadingState.update { Loading }
                update()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    val state = combine(
        userState,
        sourcesState,
        sourcesFailedState,
        loadingState,
    ) { state ->
        StreamingSettingsState(
            user = state[0] as User?,
            sources = state[1] as ImmutableMap<String, ImmutableList<StreamingSource>>?,
            sourcesFailed = state[2] as Boolean,
            loading = state[3] as LoadingState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
