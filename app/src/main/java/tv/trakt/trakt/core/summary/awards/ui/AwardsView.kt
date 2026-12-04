package tv.trakt.trakt.core.summary.awards.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.awards.AwardEntry
import tv.trakt.trakt.core.summary.awards.model.AwardGroup
import tv.trakt.trakt.core.summary.recap.ui.RecapCard
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.TraktTheme

private const val META_SEPARATOR = " · "

@Composable
internal fun AwardsView(
    groups: ImmutableList<AwardGroup>,
    onPersonClick: (SlugId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        groups.forEach { group ->
            Row(
                verticalAlignment = CenterVertically,
                horizontalArrangement = spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TraktHeader(
                    title = group.name,
                    subtitle = groupMeta(group),
                    modifier = Modifier.weight(1F),
                )
                Text(
                    text = groupTally(group),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.meta,
                )
            }
            RecapCard {
                Column(verticalArrangement = spacedBy(12.dp)) {
                    group.entries.forEach { entry ->
                        AwardRow(
                            entry = entry,
                            onPersonClick = onPersonClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun groupMeta(group: AwardGroup): String? {
    val latest = group.years.firstOrNull() ?: return null
    val first = group.years.last()
    val edition = group.edition
    return when {
        latest != first -> stringResource(R.string.text_award_year_range, first, latest)
        edition != null -> listOf(ordinalLabel(edition), latest.toString()).joinToString(META_SEPARATOR)
        else -> latest.toString()
    }
}

@Composable
private fun groupTally(group: AwardGroup): AnnotatedString {
    val highlight = SpanStyle(color = TraktTheme.colors.awardWinner, fontWeight = W600)
    return when {
        group.wins > 0 -> highlightedStringResource(
            id = R.string.text_award_tally_wins,
            highlight = highlight,
            group.wins,
            group.nominations,
        )
        group.isPending -> AnnotatedString(stringResource(R.string.text_award_tally_pending, group.nominations))
        else -> AnnotatedString(nominationsLabel(group.nominations))
    }
}

@Composable
private fun AwardRow(
    entry: AwardEntry,
    onPersonClick: (SlugId) -> Unit,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1F)) {
            Text(
                text = entry.category,
                color = if (entry.won == true) TraktTheme.colors.textPrimary else TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
            )
            Text(
                text = entry.year.toString(),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
            )
            if (entry.personName != null) {
                Text(
                    text = entry.personName.orEmpty(),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.paragraphSmaller,
                    modifier = Modifier.onClick(enabled = entry.personSlug != null) {
                        entry.personSlug?.let(onPersonClick)
                    },
                )
            }
        }

        AwardTag(won = entry.won)
    }
}

@Composable
private fun AwardTag(won: Boolean?) {
    val text = when (won) {
        true -> stringResource(R.string.tag_text_award_won)
        false -> stringResource(R.string.tag_text_award_nominee)
        null -> stringResource(R.string.tag_text_award_pending)
    }
    Text(
        text = text,
        color = if (won == true) TraktTheme.colors.textPrimary else TraktTheme.colors.textSecondary,
        style = TraktTheme.typography.paragraphSmaller.copy(fontWeight = W600),
        modifier = Modifier
            .background(TraktTheme.colors.chipContainer, RoundedCornerShape(percent = 50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
