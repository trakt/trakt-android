@file:OptIn(ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.ui.views

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.CrewPerson
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.summary.credits.model.CrewCredit
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.people.model.crewJobStringRes
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.SpoilerBlur
import tv.trakt.trakt.ui.components.chips.InfoChip
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun CrewCreditsRow(
    credits: ImmutableList<CrewCredit>,
    contentPadding: PaddingValues,
    onPersonClick: (Person, PersonCreditsRole) -> Unit,
    modifier: Modifier = Modifier,
    spoilersHidden: Boolean = false,
    onEpisodeCountReveal: () -> Unit = {},
) {
    LazyRow(
        state = rememberLazyListState(),
        cacheWindow = rememberCacheWindow(1F),
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        modifier = modifier.fillMaxWidth(),
    ) {
        items(
            items = credits,
            key = { it.crew.person.ids.trakt.value },
        ) { credit ->
            CrewCreditCard(
                credit = credit,
                spoilersHidden = spoilersHidden,
                onEpisodeCountReveal = onEpisodeCountReveal,
                onClick = { onPersonClick(credit.crew.person, credit.firstRole) },
            )
        }
    }
}

@Composable
private fun CrewCreditCard(
    credit: CrewCredit,
    spoilersHidden: Boolean,
    onEpisodeCountReveal: () -> Unit,
    onClick: () -> Unit,
) {
    val crew = credit.crew
    val jobs = crew.jobs
        .map { job -> crewJobStringRes(job)?.let { stringResource(it) } ?: job }
        .joinToString(", ")

    VerticalMediaCard(
        title = "",
        imageUrl = crew.person.images?.getHeadshotUrl(),
        onClick = onClick,
        more = false,
        cardContent = {
            if (crew.episodesCount > 0) {
                SpoilerBlur(
                    hidden = spoilersHidden,
                    onReveal = onEpisodeCountReveal,
                ) {
                    InfoChip(
                        text = stringResource(R.string.tag_text_number_of_episodes, crew.episodesCount),
                        containerColor = TraktTheme.colors.chipContainerOnContent,
                    )
                }
            }
        },
        chipContent = {
            Column(
                verticalArrangement = spacedBy(1.dp),
                modifier = Modifier.onClick(onClick = onClick),
            ) {
                Text(
                    text = crew.person.name,
                    style = TraktTheme.typography.cardTitle,
                    color = TraktTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = Ellipsis,
                )

                Text(
                    text = jobs,
                    style = TraktTheme.typography.cardSubtitle,
                    color = TraktTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = Ellipsis,
                )
            }
        },
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        CrewCreditsRow(
            credits = persistentListOf(
                CrewCredit(
                    crew = CrewPerson(
                        person = PreviewData.person1,
                        jobs = persistentListOf("Creator", "Director"),
                        episodesCount = 6,
                    ),
                    firstRole = PersonCreditsRole.CreatedBy,
                ),
                CrewCredit(
                    crew = CrewPerson(
                        person = PreviewData.person2,
                        jobs = persistentListOf("Writer"),
                    ),
                    firstRole = PersonCreditsRole.Writing,
                ),
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
            onPersonClick = { _, _ -> },
        )
    }
}
