package tv.trakt.trakt.common.networking.api.v3.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class V3ClientStateRequest(
    val value: JsonElement,
)
