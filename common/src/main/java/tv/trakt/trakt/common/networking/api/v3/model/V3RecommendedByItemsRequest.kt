package tv.trakt.trakt.common.networking.api.v3.model

import kotlinx.serialization.Serializable

@Serializable
data class V3RecommendedByItemsRequest(
    val items: List<Item>,
) {
    @Serializable
    data class Item(
        val type: String,
        val id: Int,
    )
}
