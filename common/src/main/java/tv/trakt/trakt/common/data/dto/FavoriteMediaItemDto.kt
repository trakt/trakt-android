package tv.trakt.trakt.common.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.networking.MovieCalendarDto
import tv.trakt.trakt.common.networking.ShowCalendarsDto

/** The generated model requires both titles, but each item carries only one. */
@Serializable
data class FavoriteMediaItemDto(
    val rank: Int,
    @SerialName("listed_at") val listedAt: String,
    val show: ShowCalendarsDto? = null,
    val movie: MovieCalendarDto? = null,
)
