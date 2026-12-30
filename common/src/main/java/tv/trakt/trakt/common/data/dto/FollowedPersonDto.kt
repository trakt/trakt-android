package tv.trakt.trakt.common.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.networking.PersonDto

@Serializable
data class FollowedPersonDto(
    @SerialName("followed_at")
    val followedAt: String,
    val person: PersonDto,
)
