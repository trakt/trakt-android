package tv.trakt.trakt.common.model.awards

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId

@Immutable
data class AwardMedia(
    val type: MediaType,
    val id: TraktId,
    val slug: SlugId,
    val title: String,
)
