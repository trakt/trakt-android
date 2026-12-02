package tv.trakt.trakt.common.networking.api.v3.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class V3MediaLoreResponse(
    val kind: String,
    val setup: List<String> = emptyList(),
    val watchFirst: V3LoreWatchFirst? = null,
    val earlier: List<V3LoreTitle> = emptyList(),
    val attribution: String? = null,
    val locked: V3LoreLocked? = null,
    val lore: List<String>? = null,
    val previously: List<V3LorePreviouslyMovie>? = null,
    val previouslyShows: List<V3LorePreviouslyShow>? = null,
) {
    @Immutable
    @Serializable
    data class V3LoreWatchFirst(
        val verdict: String,
        val note: String = "",
        val movies: List<V3LoreTitle> = emptyList(),
        val shows: List<V3LoreTitle>? = null,
    )

    @Immutable
    @Serializable
    data class V3LoreTitle(
        val id: Long,
        val slug: String,
        val title: String,
        val year: Int? = null,
        val poster: String? = null,
    )

    @Immutable
    @Serializable
    data class V3LoreLocked(
        val lore: Int = 0,
        val previously: Int = 0,
    )

    @Immutable
    @Serializable
    data class V3LorePreviouslyMovie(
        val movie: V3LoreTitle,
        val summary: String,
    )

    @Immutable
    @Serializable
    data class V3LorePreviouslyShow(
        val show: V3LoreTitle,
        val summary: String,
    )
}
