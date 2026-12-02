package tv.trakt.trakt.ui.components.dateselection

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.core.checkin.model.CheckInState

@Immutable
internal data class DateSelectionState(
    val checkIn: CheckInState = CheckInState.Idle,
) {
    val hasActiveCheckIn: Boolean
        get() = checkIn is CheckInState.ActiveMovie || checkIn is CheckInState.ActiveEpisode
}
