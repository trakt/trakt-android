package tv.trakt.trakt.core.summary.people.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.model.Episode

@Immutable
internal data class PersonEpisodeCredit(
    val episode: Episode,
    val characters: ImmutableList<String>,
    val jobs: ImmutableList<String>,
)
