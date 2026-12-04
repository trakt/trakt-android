package tv.trakt.trakt.core.summary.awards.ui

import android.graphics.Typeface
import android.icu.text.PluralRules
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import tv.trakt.trakt.common.model.awards.AwardCeremonyKey
import tv.trakt.trakt.core.summary.awards.model.AwardBadge
import tv.trakt.trakt.core.summary.awards.model.AwardGroup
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

@Composable
internal fun personAwardsBadgeLabel(badge: AwardBadge): String {
    val prize = badge.ceremony.prizeRes()
    return when {
        badge.wins > 0 && prize != null -> stringResource(prize)
        badge.wins > 0 -> listOf(winsLabel(badge.wins), nominationsLabel(badge.nominations)).joinToString(" • ")
        else -> nominationsLabel(badge.nominations)
    }
}

@Composable
internal fun awardsHeadline(
    group: AwardGroup,
    highlight: SpanStyle,
): AnnotatedString {
    val prize = group.key.prizeRes()
    return when {
        group.wins > 0 && prize != null -> {
            AnnotatedString(stringResource(prize), highlight)
        }
        group.wins > 0 -> {
            buildAnnotatedString {
                val awards = stringResource(R.string.text_award_count, group.wins, awardName(group.key, group.wins))
                val text = stringResource(R.string.text_award_summary_wins, awards, nominationsLabel(group.nominations))
                val start = text.indexOf(awards).coerceAtLeast(0)
                append(text)
                addStyle(highlight, start, start + awards.length)
            }
        }
        else -> {
            val id = when (group.nominations) {
                1 -> R.string.text_award_nomination_summary_one
                else -> R.string.text_award_nomination_summary_other
            }
            AnnotatedString(stringResource(id, group.nominations, awardName(group.key, 1)), highlight)
        }
    }
}

@Composable
private fun awardName(
    key: AwardCeremonyKey,
    count: Int,
): String {
    return when (count) {
        1 -> stringResource(key.singleNameRes())
        else -> stringResource(key.nameRes())
    }
}

@StringRes
private fun AwardCeremonyKey.singleNameRes(): Int {
    return when (this) {
        AwardCeremonyKey.Oscars -> R.string.text_award_name_oscars_one
        AwardCeremonyKey.GoldenGlobes -> R.string.text_award_name_golden_globes_one
        AwardCeremonyKey.Emmys -> R.string.text_award_name_emmys_one
        AwardCeremonyKey.EmmysCreativeArts -> R.string.text_award_name_emmys_creative_arts_one
        AwardCeremonyKey.Cannes -> R.string.text_award_name_cannes_one
        AwardCeremonyKey.Venice -> R.string.text_award_name_venice_one
        AwardCeremonyKey.Berlin -> R.string.text_award_name_berlin_one
        AwardCeremonyKey.Other -> R.string.text_award_name_other_one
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

@Composable
internal fun ordinalLabel(value: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    val id = when (PluralRules.forLocale(locale, PluralRules.PluralType.ORDINAL).select(value.toDouble())) {
        PluralRules.KEYWORD_ONE -> R.string.text_ordinal_one
        PluralRules.KEYWORD_TWO -> R.string.text_ordinal_two
        PluralRules.KEYWORD_FEW -> R.string.text_ordinal_few
        else -> R.string.text_ordinal_other
    }
    return stringResource(id, value)
}

/**
 * Formats a string resource and applies [highlight] to its `<b>` parts, which `stringResource` drops.
 */
@Composable
internal fun highlightedStringResource(
    @StringRes id: Int,
    highlight: SpanStyle,
    vararg args: Any,
): AnnotatedString {
    val text = LocalResources.current.getText(id)
    val spanned = text as? Spanned ?: return AnnotatedString(text.toString().format(*args))
    val boldRanges = spanned.getSpans(0, spanned.length, StyleSpan::class.java)
        .filter { it.style == Typeface.BOLD }
        .map { spanned.getSpanStart(it) until spanned.getSpanEnd(it) }
    val breaks = (listOf(0, spanned.length) + boldRanges.flatMap { listOf(it.first, it.last + 1) })
        .distinct()
        .sorted()
    return buildAnnotatedString {
        breaks.zipWithNext().forEach { (start, end) ->
            val part = spanned.substring(start, end).format(*args)
            if (boldRanges.any { start in it }) {
                withStyle(highlight) { append(part) }
            } else {
                append(part)
            }
        }
    }
}
