package tv.trakt.trakt.core.summary.awards.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.trakt.trakt.common.model.awards.AwardCeremonyKey
import tv.trakt.trakt.core.summary.awards.model.AwardBadge
import tv.trakt.trakt.resources.R

@Composable
internal fun awardsBadgeTitle(badge: AwardBadge): String {
    return stringResource(badge.ceremony.nameRes())
}

@Composable
internal fun awardsBadgeLabel(badge: AwardBadge): String {
    val prize = badge.ceremony.prizeRes()
    return when {
        badge.wins > 0 && prize != null -> stringResource(prize)
        badge.wins > 0 -> winsLabel(badge.wins)
        else -> nominationsLabel(badge.nominations)
    }
}

@StringRes
private fun AwardCeremonyKey.nameRes(): Int {
    return when (this) {
        AwardCeremonyKey.Oscars -> R.string.text_award_name_oscars_other
        AwardCeremonyKey.GoldenGlobes -> R.string.text_award_name_golden_globes_other
        AwardCeremonyKey.Emmys -> R.string.text_award_name_emmys_other
        AwardCeremonyKey.EmmysCreativeArts -> R.string.text_award_name_emmys_creative_arts_other
        AwardCeremonyKey.Cannes -> R.string.text_award_name_cannes_other
        AwardCeremonyKey.Venice -> R.string.text_award_name_venice_other
        AwardCeremonyKey.Berlin -> R.string.text_award_name_berlin_other
        AwardCeremonyKey.Other -> R.string.text_award_name_other_other
    }
}

@StringRes
private fun AwardCeremonyKey.prizeRes(): Int? {
    return when (this) {
        AwardCeremonyKey.Cannes -> R.string.text_award_prize_cannes
        AwardCeremonyKey.Venice -> R.string.text_award_prize_venice
        AwardCeremonyKey.Berlin -> R.string.text_award_prize_berlin
        AwardCeremonyKey.Oscars,
        AwardCeremonyKey.GoldenGlobes,
        AwardCeremonyKey.Emmys,
        AwardCeremonyKey.EmmysCreativeArts,
        AwardCeremonyKey.Other,
        -> null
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
