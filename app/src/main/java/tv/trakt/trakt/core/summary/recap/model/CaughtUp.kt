package tv.trakt.trakt.core.summary.recap.model

import androidx.compose.runtime.Immutable

@Immutable
internal data class CaughtUp(
    val season: Int,
    val episodes: Int,
    val seasons: List<Int>,
)
