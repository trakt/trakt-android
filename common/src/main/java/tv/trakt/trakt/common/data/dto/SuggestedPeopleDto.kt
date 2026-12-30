package tv.trakt.trakt.common.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.networking.PersonDto

@Serializable
data class SuggestedPeopleDto(
    val source: String,
    val people: List<Suggestion> = emptyList(),
) {
    @Serializable
    data class Suggestion(
        val person: PersonDto,
        val role: String,
        @SerialName("watched_count")
        val watchedCount: Int = 0,
    )
}
