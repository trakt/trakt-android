@file:OptIn(ExperimentalFoundationApi::class)
@file:Suppress("FunctionName")

package tv.trakt.trakt.core.summary.shows.features.seasons.all.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterStart
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.CastPerson
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.core.ratings.ui.ratingbar.UserRatingBar
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.shows.features.seasons.all.AllShowSeasonsState
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons
import tv.trakt.trakt.core.summary.ui.people.PeopleMode
import tv.trakt.trakt.core.summary.ui.people.PeopleSection
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.theme.TraktTheme

internal fun LazyListScope.SeasonInfoSection(
    contentPadding: PaddingValues,
    state: AllShowSeasonsState,
    searchState: TextFieldState,
    onPersonClick: (person: Person, role: PersonCreditsRole?) -> Unit,
    onModeClick: ((PeopleMode) -> Unit),
    onRatingClick: (Int) -> Unit = {},
    onRatingRemoveClick: () -> Unit = {},
    onSpoilerReveal: () -> Unit = {},
) {
    val spoilerHidden = state.user?.settings?.hideSpoilers == true &&
        !state.items.isSelectedSeasonWatched

    item(
        key = "season_info",
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
                .graphicsLayer {
                    translationY = -2.dp.toPx()
                },
        ) {
            val userRatingVisible = state.seasonUserRating.loading == Done &&
                (state.items.isSelectedSeasonStarted || state.seasonUserRating.rating != null)

            if (userRatingVisible) {
                UserRatingBar(
                    key = state.items.selectedSeason?.ids?.trakt?.value?.toString(),
                    rating = state.seasonUserRating.rating?.rating,
                    favoriteVisible = false,
                    spacing = 5.dp,
                    textSpacing = 38.dp,
                    onRatingClick = onRatingClick,
                    onRatingRemoveClick = onRatingRemoveClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp)
                        .graphicsLayer {
                            translationY = 4.dp.toPx()
                        },
                )
            }

            Column(
                verticalArrangement = spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 3.dp),
                ) {
                    TraktSectionHeader(
                        title = stringResource(R.string.section_title_seasons_overview),
                        chevron = false,
                        collapsable = false,
                    )
                }

                SeasonRatingView(
                    state = state,
                )

                val overview = state.items.selectedSeason?.overview ?: ""
                var overviewCollapsed by remember { mutableStateOf(true) }
                Text(
                    text = overview
                        .ifBlank { stringResource(R.string.text_overview_placeholder) },
                    style = TraktTheme.typography.paragraphSmall,
                    color = TraktTheme.colors.textSecondary,
                    minLines = 3,
                    maxLines = if (overviewCollapsed) 3 else Int.MAX_VALUE,
                    textAlign = TextAlign.Start,
                    overflow = Ellipsis,
                    modifier = Modifier.onClick {
                        overviewCollapsed = !overviewCollapsed
                    },
                )
            }
        }
    }

    PeopleSection(
        contentPadding = contentPadding,
        cast = state.items.selectedSeasonCast,
        crew = state.items.selectedSeasonCrew,
        mode = state.peopleMode,
        loading = state.items.isSeasonPeopleLoading,
        spoilerHidden = spoilerHidden,
        searchState = searchState,
        onModeClick = onModeClick,
        onPersonClick = onPersonClick,
        onSpoilerReveal = onSpoilerReveal,
    )
}

@Composable
private fun SeasonRatingView(state: AllShowSeasonsState) {
    Row(
        horizontalArrangement = spacedBy(3.dp, Alignment.Start),
        verticalAlignment = CenterVertically,
    ) {
        val traktRating = state.items.selectedSeason?.rating?.ratingPercent ?: 0
        val textStyle = TraktTheme.typography.cardTitle.copy(fontSize = 12.sp)

        Icon(
            painter = painterResource(R.drawable.ic_star_trakt_on),
            contentDescription = null,
            modifier = Modifier.height(16.dp),
            tint = when {
                traktRating > 0 -> TraktTheme.colors.accentPalette.shade400
                else -> TraktTheme.colors.textSecondary
            },
        )

        Box {
            Text(
                text = when {
                    traktRating > 0 -> "$traktRating%"
                    else -> "-"
                },
                color = when {
                    traktRating > 0 -> TraktTheme.colors.textPrimary
                    else -> TraktTheme.colors.textSecondary
                },
                style = textStyle,
            )
            Text(
                text = "00",
                color = Color.Transparent,
                style = textStyle,
            )
        }
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun PreviewSeasonInfoSection() {
    TraktTheme {
        val contentPadding = PaddingValues(
            horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
        )
        val cast = listOf(
            CastPerson(person = PreviewData.person1, characters = listOf("Walter White")),
            CastPerson(
                person = PreviewData.person2.copy(name = "Jane Roe"),
                characters = listOf("Skyler White"),
            ),
        ).toImmutableList()
        val searchState = rememberTextFieldState()

        LazyColumn(
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxSize()
                .background(TraktTheme.colors.backgroundPrimary),
        ) {
            SeasonInfoSection(
                contentPadding = contentPadding,
                state = AllShowSeasonsState(
                    show = PreviewData.show1,
                    peopleMode = PeopleMode.Cast,
                    items = ShowSeasons(
                        selectedSeason = PreviewData.season1.copy(number = 1),
                        selectedSeasonCast = cast,
                    ),
                ),
                searchState = searchState,
                onPersonClick = { _, _ -> },
                onModeClick = {},
            )
        }
    }
}
