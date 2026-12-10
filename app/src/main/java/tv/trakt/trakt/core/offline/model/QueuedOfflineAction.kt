package tv.trakt.trakt.core.offline.model

import kotlinx.serialization.Serializable

@Serializable
internal data class QueuedOfflineAction(
    val id: String,
    val action: OfflineAction,
    val serverErrors: Int = 0,
)
