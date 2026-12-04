package tv.trakt.trakt.ui.components.dateselection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.checkin.model.CheckInState
import tv.trakt.trakt.core.notifications.usecases.EnableNotificationsUseCase

@Suppress("UNCHECKED_CAST", "USELESS_CAST")
internal class DateSelectionViewModel(
    checkInManager: CheckInManager,
    private val enableNotificationsUseCase: EnableNotificationsUseCase,
) : ViewModel() {
    private val initialState = DateSelectionState()

    suspend fun enableNotifications() {
        enableNotificationsUseCase.enableNotifications(true)
    }

    val state = combine(
        checkInManager.observe(),
    ) { state ->
        DateSelectionState(
            checkIn = state[0] as CheckInState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
