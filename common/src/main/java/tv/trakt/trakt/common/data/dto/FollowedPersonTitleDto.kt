package tv.trakt.trakt.common.data.dto

import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.networking.MovieDto
import tv.trakt.trakt.common.networking.PersonDto
import tv.trakt.trakt.common.networking.ShowDto

@Serializable
data class FollowedPersonTitleDto(
    val movie: MovieDto? = null,
    val show: ShowDto? = null,
    val people: List<Credit> = emptyList(),
) {
    @Serializable
    data class Credit(
        val person: PersonDto,
    )
}
