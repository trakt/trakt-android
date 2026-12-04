package tv.trakt.trakt.common.networking.api.v3.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class V3SeasonRecapResponse(
    val season: Int,
    val recap: String,
    val keyPoints: List<String> = emptyList(),
    val whereThingsStand: List<V3RecapLine> = emptyList(),
    val attribution: String? = null,
    val expanded: String? = null,
    val storySegment: String? = null,
)

@Immutable
@Serializable
data class V3ShowRecapStoryResponse(
    val checkpoint: Int,
    val segments: List<Segment> = emptyList(),
    val latest: Latest,
) {
    @Immutable
    @Serializable
    data class Segment(
        val season: Int,
        val text: String,
    )

    @Immutable
    @Serializable
    data class Latest(
        val whereThingsStand: List<V3RecapLine> = emptyList(),
    )
}

@Immutable
@Serializable
data class V3RecapLine(
    val text: String,
    val people: List<Person> = emptyList(),
) {
    @Immutable
    @Serializable
    data class Person(
        val character: String? = null,
        val person: V3RecapPerson,
    )

    @Immutable
    @Serializable
    data class V3RecapPerson(
        val ids: Ids,
        val name: String,
        val images: Images? = null,
    )

    @Immutable
    @Serializable
    data class Ids(
        val trakt: Long,
        val slug: String,
    )

    @Immutable
    @Serializable
    data class Images(
        val headshot: List<String>? = null,
    )
}
