@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.summary.shows.features.seasons.all.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment.Companion.CenterEnd
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.summary.shows.features.seasons.all.AllShowSeasonsState
import tv.trakt.trakt.core.summary.shows.features.seasons.model.SeasonItem
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons
import tv.trakt.trakt.core.summary.shows.features.seasons.ui.SeasonDropdownHeader
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val MinTouchTarget = 48.dp

@Composable
internal fun SeasonsTitleBar(
    state: AllShowSeasonsState,
    title: String?,
    subtitle: String?,
    onSeasonClick: (SeasonItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(TraktTheme.size.titleBarHeight)
            .graphicsLayer { translationX = -2.dp.toPx() },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back_arrow),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
            modifier = Modifier.onClick { onBackClick() },
        )

        val seasonNumbers = remember(state.items.seasons) {
            state.items.seasons.map { it.season.number }.toImmutableList()
        }

        Box(
            modifier = Modifier.weight(1F),
        ) {
            SeasonDropdownHeader(
                seasons = seasonNumbers,
                selectedSeason = state.items.selectedSeason?.number,
                title = title ?: stringResource(R.string.list_title_seasons),
                subtitle = subtitle ?: "",
                onSeasonClick = { number ->
                    state.items.seasons
                        .firstOrNull { it.season.number == number }
                        ?.let(onSeasonClick)
                },
            )
        }

        if (onMoreClick != null) {
            Box(
                contentAlignment = CenterEnd,
                modifier = Modifier
                    .size(MinTouchTarget)
                    .onClick { onMoreClick() },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vertical),
                    tint = TraktTheme.colors.textPrimary,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun PreviewSeasonsTitleBar() {
    TraktTheme {
        val seasons = (1..5).map { n ->
            SeasonItem(
                season = PreviewData.season1.copy(
                    ids = PreviewData.season1.ids.copy(trakt = n.toTraktId()),
                    number = n,
                ),
                isWatched = n < 3,
            )
        }.toImmutableList()

        SeasonsTitleBar(
            state = AllShowSeasonsState(
                show = PreviewData.show1,
                items = ShowSeasons(
                    seasons = seasons,
                    selectedSeason = PreviewData.season1.copy(number = 1),
                ),
            ),
            title = stringResource(R.string.text_season_number, 1),
            subtitle = PreviewData.show1.title,
            onSeasonClick = {},
            onBackClick = {},
            onMoreClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .background(TraktTheme.colors.backgroundPrimary),
        )
    }
}
