package tv.trakt.trakt.wear.core.checkin

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.reactions.MediaReaction

@Immutable
internal data class CheckInState(
    val checkIn: WearCheckIn? = null,
    val loading: LoadingState = LoadingState.Loading,
    val stopping: Boolean = false,
    val reactionPending: MediaReaction? = null,
)
