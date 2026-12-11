package tv.trakt.trakt.core.main.ui.offline

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.core.offline.model.OfflineSyncResult

@Immutable
internal data class OfflineState(
    val offline: Boolean = false,
    val syncResult: OfflineSyncResult? = null,
)
