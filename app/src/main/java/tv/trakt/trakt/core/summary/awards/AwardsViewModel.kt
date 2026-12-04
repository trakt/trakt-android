package tv.trakt.trakt.core.summary.awards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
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
import tv.trakt.trakt.common.model.awards.AwardEntry
import tv.trakt.trakt.core.featureflags.model.FeatureFlag
import tv.trakt.trakt.core.featureflags.usecases.FeatureFlagsUseCase
import tv.trakt.trakt.core.summary.awards.model.AwardsTarget
import tv.trakt.trakt.core.summary.awards.usecases.GetAwardsUseCase

@Suppress("UNCHECKED_CAST")
internal class AwardsViewModel(
    private val target: AwardsTarget,
    private val getAwardsUseCase: GetAwardsUseCase,
    private val featureFlagsUseCase: FeatureFlagsUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = AwardsState()

    private val enabledState = MutableStateFlow(initialState.enabled)
    private val entriesState = MutableStateFlow(initialState.entries)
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
                entriesState.update { getAwardsUseCase.getAwards(target).toImmutableList() }
                loadingState.update { Done }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    entriesState.update { persistentListOf() }
                    loadingState.update { Done }
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun clearData() {
        loadJob?.cancel()
        entriesState.update { persistentListOf() }
    }

    fun onOpen(source: String = SOURCE_CHIP) {
        analytics.logAwardsOpen(
            source = source,
            type = when (target) {
                is AwardsTarget.Movie -> "movie"
                is AwardsTarget.Show -> "show"
                is AwardsTarget.Person -> "person"
            },
        )
    }

    val state = combine(
        enabledState,
        entriesState,
        loadingState,
    ) { state ->
        AwardsState(
            enabled = state[0] as Boolean,
            entries = state[1] as ImmutableList<AwardEntry>,
            loading = state[2] as LoadingState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    companion object {
        const val SOURCE_CHIP = "chip"
        const val SOURCE_TIMELINE = "timeline"
    }
}
