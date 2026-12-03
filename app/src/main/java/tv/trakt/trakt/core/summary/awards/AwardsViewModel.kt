package tv.trakt.trakt.core.summary.awards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.featureflags.model.FeatureFlag
import tv.trakt.trakt.core.featureflags.usecases.FeatureFlagsUseCase
import tv.trakt.trakt.core.summary.awards.model.AwardGroup
import tv.trakt.trakt.core.summary.awards.usecases.GetAwardsUseCase

@Suppress("UNCHECKED_CAST")
internal class AwardsViewModel(
    private val mediaType: MediaType,
    private val mediaId: TraktId,
    private val getAwardsUseCase: GetAwardsUseCase,
    private val featureFlagsUseCase: FeatureFlagsUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = AwardsState(mediaType = mediaType)

    private val enabledState = MutableStateFlow(initialState.enabled)
    private val groupsState = MutableStateFlow(initialState.groups)
    private val loadingState = MutableStateFlow(initialState.loading)

    private var loadJob: Job? = null

    init {
        observeEnabled()
    }

    private fun observeEnabled() {
        featureFlagsUseCase.observeEnabled(FeatureFlag.Awards)
            .distinctUntilChanged()
            .onEach { enabled ->
                enabledState.update { enabled }
                if (enabled) loadData() else clearData()
            }
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                loadingState.update { Loading }
                groupsState.update { getAwardsUseCase.getAwards(mediaType, mediaId).toImmutableList() }
                loadingState.update { Done }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    groupsState.update { emptyList<AwardGroup>().toImmutableList() }
                    loadingState.update { Done }
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun clearData() {
        loadJob?.cancel()
        groupsState.update { emptyList<AwardGroup>().toImmutableList() }
    }

    fun onOpen() {
        analytics.logAwardsOpen(
            source = OPEN_SOURCE,
            type = if (mediaType == MediaType.Show) "show" else "movie",
        )
    }

    val state = combine(
        enabledState,
        groupsState,
        loadingState,
    ) { state ->
        AwardsState(
            mediaType = mediaType,
            enabled = state[0] as Boolean,
            groups = state[1] as ImmutableList<AwardGroup>,
            loading = state[2] as LoadingState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    private companion object {
        const val OPEN_SOURCE = "chip"
    }
}
