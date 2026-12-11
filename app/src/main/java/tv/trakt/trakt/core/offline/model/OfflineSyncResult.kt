package tv.trakt.trakt.core.offline.model

internal data class OfflineSyncResult(
    val synced: Int,
    val failed: Int,
)
