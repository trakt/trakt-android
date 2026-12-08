@file:OptIn(FlowPreview::class)

package tv.trakt.trakt.core.main.ui.offline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import tv.trakt.trakt.common.networking.helpers.ConnectivityMonitor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Network handovers (Wi-Fi to mobile) drop connectivity briefly; wait before reporting offline.
private val OfflineDelay = 2.seconds

@Suppress("UNCHECKED_CAST")
internal class OfflineViewModel(
    private val connectivityMonitor: ConnectivityMonitor,
) : ViewModel() {
    private val initialState = OfflineState()

    private val offlineState = MutableStateFlow(initialState.offline)

    init {
        observeConnectivity()
    }

    private fun observeConnectivity() {
        connectivityMonitor.observeOnline()
            .debounce { online -> if (online) Duration.ZERO else OfflineDelay }
            .onEach { online -> offlineState.update { !online } }
            .launchIn(viewModelScope)
    }

    val state = combine(
        offlineState,
    ) { state ->
        OfflineState(
            offline = state[0] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
