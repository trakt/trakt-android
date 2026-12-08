package tv.trakt.trakt.core.main.ui.offline

import androidx.compose.runtime.Immutable

@Immutable
internal data class OfflineState(
    val offline: Boolean = false,
)
