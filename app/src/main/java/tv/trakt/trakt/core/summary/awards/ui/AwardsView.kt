package tv.trakt.trakt.core.summary.awards.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.awards.AwardCeremonyKey
import tv.trakt.trakt.common.model.awards.AwardEntry
import tv.trakt.trakt.common.model.awards.AwardMedia
import tv.trakt.trakt.core.summary.awards.model.AwardGroup
import tv.trakt.trakt.core.summary.awards.model.AwardNomination
import tv.trakt.trakt.core.summary.recap.ui.RecapCard
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.TraktTheme

private const val META_SEPARATOR = " • "
private val AwardImageSize = 48.dp
private val AwardPlaceholderIconSize = 22.dp

@Composable
internal fun AwardsView(
    groups: ImmutableList<AwardGroup>,
    onPersonClick: (SlugId) -> Unit,
    modifier: Modifier = Modifier,
    onMediaClick: (AwardMedia) -> Unit = {},
) {
    var collapsedIds by remember { mutableStateOf(persistentSetOf<String>()) }

    Column(
        verticalArrangement = spacedBy(28.dp),
        modifier = modifier,
    ) {
        groups.forEach { group ->
            val expanded = group.id !in collapsedIds
            Column {
                Row(
                    verticalAlignment = CenterVertically,
                    horizontalArrangement = spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onClick {
                            collapsedIds =
                                if (expanded) collapsedIds.adding(group.id) else collapsedIds.removing(group.id)
                        },
                ) {
                    TraktHeader(
                        title = group.decade?.let { stringResource(R.string.text_award_decade, it) } ?: group.name,
                        subtitle = groupMeta(group)?.replace("·", "•"),
                        modifier = Modifier.weight(1F),
                    )
                    Text(
                        text = groupTally(group),
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.meta
                            .copy(fontSize = 12.sp),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_dropdown),
                        contentDescription = null,
                        tint = TraktTheme.colors.textSecondary,
                        modifier = Modifier
                            .rotate(if (expanded) 0F else -180F)
                            .size(15.dp),
                    )
                }
                if (expanded) {
                    RecapCard(
                        containerColor = TraktTheme.colors.dialogOnContainer,
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        Column(verticalArrangement = spacedBy(16.dp)) {
                            group.entries.forEach { nomination ->
                                AwardRow(
                                    nomination = nomination,
                                    onPersonClick = onPersonClick,
                                    onMediaClick = onMediaClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun groupMeta(group: AwardGroup): String? {
    if (group.decade != null) return null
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
        group.wins > 0 -> {
            highlightedStringResource(
                id = R.string.text_award_tally_wins,
                highlight = highlight,
                group.wins,
                group.nominations,
            )
        }
        group.isPending -> {
            AnnotatedString(stringResource(R.string.text_award_tally_pending, group.nominations))
        }
        else -> {
            AnnotatedString(nominationsLabel(group.nominations))
        }
    }
}

@Composable
private fun AwardRow(
    nomination: AwardNomination,
    onPersonClick: (SlugId) -> Unit,
    onMediaClick: (AwardMedia) -> Unit,
) {
    val entry = nomination.entry
    val personSlug = entry.personSlug.takeUnless { nomination.isShared }

    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        AwardImage(
            imageUrl = entry.personImageUrl.takeUnless { nomination.isShared },
            won = entry.won,
            modifier = Modifier.onClick(enabled = personSlug != null) {
                personSlug?.let(onPersonClick)
            },
        )

        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.weight(1F),
        ) {
            Text(
                text = entry.category,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
            )
            val media = entry.media
            if (media != null) {
                Text(
                    text = media.title,
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.paragraphSmaller,
                    modifier = Modifier.onClick { onMediaClick(media) },
                )
                Text(
                    text = listOf(entry.ceremonyName, entry.year.toString()).joinToString(META_SEPARATOR),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.paragraphSmaller,
                )
            }
            if (entry.personName != null) {
                AwardRecipients(
                    recipients = nomination.recipients,
                    onPersonClick = onPersonClick,
                )
            }
            if (media == null) {
                Text(
                    text = entry.year.toString(),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.paragraphSmaller,
                )
            }
        }

        AwardTag(won = entry.won)
    }
}

@Composable
private fun AwardRecipients(
    recipients: ImmutableList<AwardEntry>,
    onPersonClick: (SlugId) -> Unit,
) {
    FlowRow(horizontalArrangement = spacedBy(4.dp)) {
        recipients.forEachIndexed { index, recipient ->
            val separator = if (index < recipients.lastIndex) "," else ""
            Text(
                text = recipient.personName.orEmpty() + separator,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
                modifier = Modifier.onClick(enabled = recipient.personSlug != null) {
                    recipient.personSlug?.let(onPersonClick)
                },
            )
        }
    }
}

@Composable
private fun AwardImage(
    imageUrl: String?,
    won: Boolean?,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    if (imageUrl != null) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            error = painterResource(R.drawable.ic_person_placeholder),
            modifier = modifier
                .size(AwardImageSize)
                .shadow(TraktTheme.colors.shadowSmall, shape)
                .clip(shape)
                .background(TraktTheme.colors.chipContainer),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(AwardImageSize)
                .shadow(TraktTheme.colors.shadowSmall, shape)
                .background(TraktTheme.colors.dialogOnContainer, shape)
                .background(
                    color = if (won ==
                        true
                    ) {
                        TraktTheme.colors.awardWinnerContainer
                    } else {
                        TraktTheme.colors.chipContainer
                    },
                    shape = shape,
                ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_laurel),
                contentDescription = null,
                tint = if (won == true) TraktTheme.colors.awardWinnerContent else TraktTheme.colors.textPrimary,
                modifier = Modifier.size(AwardPlaceholderIconSize),
            )
        }
    }
}

@Composable
internal fun AwardTag(won: Boolean?) {
    val text = when (won) {
        true -> stringResource(R.string.tag_text_award_won)
        false -> stringResource(R.string.tag_text_award_nominee)
        null -> stringResource(R.string.tag_text_award_pending)
    }
    Text(
        text = text,
        color = if (won == true) TraktTheme.colors.awardWinnerContent else TraktTheme.colors.textPrimary,
        style = TraktTheme.typography.paragraphSmaller.copy(fontWeight = W600),
        modifier = Modifier
            .background(
                color = if (won == true) TraktTheme.colors.awardWinnerContainer else TraktTheme.colors.chipContainer,
                shape = RoundedCornerShape(percent = 50),
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

private fun previewEntry(
    ceremony: AwardCeremonyKey,
    ceremonyName: String,
    category: String,
    year: Int,
    won: Boolean?,
    edition: Int? = null,
    personName: String? = null,
) = AwardEntry(
    ceremonySlug = ceremony.name,
    ceremonyName = ceremonyName,
    ceremony = ceremony,
    edition = edition,
    category = category,
    year = year,
    won = won,
    personSlug = personName?.let { SlugId(it.lowercase().replace(" ", "-")) },
    personName = personName,
    personImageUrl = null,
)

private val PreviewGroups = AwardGroup.fromEntries(
    listOf(
        previewEntry(AwardCeremonyKey.Oscars, "Academy Awards", "Best Picture", 2002, won = true, edition = 74),
        previewEntry(
            AwardCeremonyKey.Oscars,
            "Academy Awards",
            "Best Cinematography",
            2002,
            won = true,
            edition = 74,
            personName = "Andrew Lesnie",
        ),
        previewEntry(
            AwardCeremonyKey.Oscars,
            "Academy Awards",
            "Best Director",
            2002,
            won = false,
            edition = 74,
            personName = "Peter Jackson",
        ),
        previewEntry(
            AwardCeremonyKey.Oscars,
            "Academy Awards",
            "Best Visual Effects",
            2002,
            won = true,
            edition = 74,
            personName = "Jim Rygiel",
        ),
        previewEntry(
            AwardCeremonyKey.Oscars,
            "Academy Awards",
            "Best Visual Effects",
            2002,
            won = true,
            edition = 74,
            personName = "Randall William Cook",
        ),
        previewEntry(AwardCeremonyKey.Cannes, "Cannes Film Festival", "Palme d'Or", 1998, won = false),
        previewEntry(AwardCeremonyKey.Cannes, "Cannes Film Festival", "Grand Prix", 2002, won = false),
        previewEntry(AwardCeremonyKey.GoldenGlobes, "Golden Globe Awards", "Best Motion Picture", 2027, won = null),
    ),
).toImmutableList()

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        AwardsView(
            groups = PreviewGroups,
            onPersonClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
