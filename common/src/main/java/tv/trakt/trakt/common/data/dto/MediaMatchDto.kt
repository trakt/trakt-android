package tv.trakt.trakt.common.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class MediaMatchDto(
    val kind: String? = null,
    val match: Int? = null,
    val taste: List<Taste>? = null,
    val reasons: Reasons? = null,
) {
    @Serializable
    data class Taste(
        val slug: String,
        val name: String,
        val label: String,
    )

    @Serializable
    data class Reasons(
        val series: Series? = null,
        val lists: Lists? = null,
    )

    @Serializable
    data class Series(
        val films: List<Film> = emptyList(),
        val usual: String? = null,
    )

    @Serializable
    data class Film(
        val ids: Ids,
        val title: String,
        val stars: Int,
    )

    @Serializable
    data class Ids(
        val trakt: Int,
        val slug: String,
    )

    @Serializable
    data class Lists(
        val top: Int,
    )
}
