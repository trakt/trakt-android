package tv.trakt.trakt.wear.core.checkin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.wear.core.checkin.data.WearCheckInRepository

@Suppress("UNCHECKED_CAST")
internal class CheckInViewModel(
    private val repository: WearCheckInRepository,
) : ViewModel() {
    private val initialState = CheckInState()

    private val checkInState = MutableStateFlow(initialState.checkIn)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val stoppingState = MutableStateFlow(initialState.stopping)

    init {
        observeCheckIn()
    }

    private fun observeCheckIn() {
        repository.observe()
            .onEach { checkIn ->
                checkInState.update { checkIn }
                loadingState.update { LoadingState.Done }
            }
            .launchIn(viewModelScope)
    }

    fun refresh() {
        viewModelScope.launch {
            repository.requestRefresh()
        }
    }

    fun rate(rating: Int) {
        checkInState.update { it?.copy(rating = rating) }
        viewModelScope.launch {
            repository.requestRate(rating)
        }
    }

    fun stopCheckIn() {
        if (stoppingState.value) {
            return
        }

        stoppingState.update { true }
        viewModelScope.launch {
            try {
                repository.requestStop()
            } finally {
                stoppingState.update { false }
            }
        }
    }

    val state = combine(
        checkInState,
        loadingState,
        stoppingState,
    ) { state ->
        CheckInState(
            checkIn = state[0] as WearCheckIn?,
            loading = state[1] as LoadingState,
            stopping = state[2] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
