package tv.trakt.trakt.core.summary.recap.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

@Immutable
internal data class CaughtUp(
    val season: Int,
    val episodes: Int,
    val seasons: ImmutableList<Season>,
) {
    val nextSeason: Int?
        get() = seasons.firstOrNull { it.number > season }?.number

    @Immutable
    data class Season(
        val number: Int,
        val year: Int?,
        val episodes: Int,
    )
}
