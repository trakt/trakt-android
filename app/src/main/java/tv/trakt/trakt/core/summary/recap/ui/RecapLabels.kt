package tv.trakt.trakt.core.summary.recap.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.trakt.trakt.core.summary.recap.model.CaughtUp
import tv.trakt.trakt.resources.R

@Composable
internal fun recapScopeLabel(caughtUp: CaughtUp): String {
    return when (caughtUp.season) {
        1 -> stringResource(R.string.text_season_number, 1)
        else -> stringResource(R.string.text_recap_scope_seasons, caughtUp.season)
    }
}

@Composable
internal fun recapProgressLabel(caughtUp: CaughtUp): String? {
    if (caughtUp.seasons.size < 2) return null
    return stringResource(
        R.string.text_recap_story_progress,
        caughtUp.seasons.count { it.number <= caughtUp.season },
        caughtUp.seasons.size,
    )
}
