package tv.trakt.trakt.core.summary.people.episodes

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId

@Immutable
internal data class PersonEpisodesTarget(
    val personId: TraktId,
    val show: Show,
    val position: String? = null,
    val episodesCount: Int? = null,
)
