package tv.trakt.trakt.core.summary.episodes.features.swipehint

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.core.summary.episodes.usecases.EpisodeSwipeHintUseCase

internal class EpisodeSwipeHintViewModel(
    private val swipeHintUseCase: EpisodeSwipeHintUseCase,
) : ViewModel() {
    private val initialState = false

    private val visibleState = MutableStateFlow(initialState)

    init {
        loadHint()
    }

    private fun loadHint() {
        viewModelScope.launch {
            try {
                visibleState.update { swipeHintUseCase.isHintPending() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun dismissHint() {
        if (!visibleState.value) return
        visibleState.update { false }
        viewModelScope.launch {
            try {
                swipeHintUseCase.dismissHint()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    val state = combine(
        visibleState,
    ) { state ->
        state[0]
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
