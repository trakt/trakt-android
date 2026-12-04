package tv.trakt.trakt.common.data.dto

import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.networking.AwardCategoryDto
import tv.trakt.trakt.common.networking.AwardEventDto
import tv.trakt.trakt.common.networking.AwardMovieDto
import tv.trakt.trakt.common.networking.AwardShowDto

/**
 * The generated model requires both `movie` and `show`, but each award carries only one of them.
 */
@Serializable
data class PersonAwardDto(
    val award: AwardCategoryDto,
    val ceremony: AwardEventDto,
    val year: Int,
    val won: Boolean? = null,
    val movie: AwardMovieDto? = null,
    val show: AwardShowDto? = null,
)
