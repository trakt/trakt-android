package tv.trakt.trakt.core.summary.episodes.model

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.Episode

@Immutable
internal data class AdjacentEpisodes(
    val previous: Episode? = null,
    val next: Episode? = null,
)
