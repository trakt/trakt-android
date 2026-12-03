package tv.trakt.trakt.core.summary.awards.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.trakt.trakt.core.summary.awards.model.AwardBadge
import tv.trakt.trakt.resources.R

@Composable
internal fun awardsBadgeLabel(badge: AwardBadge): String {
    return if (badge.wins > 0) {
        winsLabel(badge.wins)
    } else {
        nominationsLabel(badge.nominations)
    }
}

@Composable
internal fun winsLabel(count: Int): String {
    return if (count == 1) {
        stringResource(R.string.text_award_wins_one, count)
    } else {
        stringResource(R.string.text_award_wins_other, count)
    }
}

@Composable
internal fun nominationsLabel(count: Int): String {
    return if (count == 1) {
        stringResource(R.string.text_award_nomination_count_one, count)
    } else {
        stringResource(R.string.text_award_nomination_count_other, count)
    }
}
