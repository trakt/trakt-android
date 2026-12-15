package tv.trakt.trakt.core.summary.shows.features.seasons.ui

import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.TraktTheme

private val MenuItemHeight = 48.dp

@Composable
internal fun SeasonDropdownHeader(
    seasons: ImmutableList<Int>,
    selectedSeason: Int?,
    onSeasonClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
) {
    var menuVisible by remember { mutableStateOf(false) }
    val dropdownScrollState = rememberScrollState()
    val density = LocalDensity.current
    val selectable = seasons.size > 1

    LaunchedEffect(menuVisible) {
        if (menuVisible) {
            val index = seasons.indexOf(selectedSeason).coerceAtLeast(0)
            if (index > 0) {
                val itemHeightPx = with(density) { MenuItemHeight.roundToPx() }
                dropdownScrollState.scrollTo(index * itemHeightPx)
            }
        }
    }

    Row(
        horizontalArrangement = spacedBy(8.dp),
        verticalAlignment = CenterVertically,
        modifier = modifier.onClick(enabled = selectable) {
            menuVisible = true
        },
    ) {
        TraktHeader(
            title = title ?: selectedSeason?.let { seasonTitle(it) } ?: stringResource(R.string.list_title_seasons),
            subtitle = subtitle,
        )

        if (selectable) {
            Box {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_all),
                    tint = TraktTheme.colors.textPrimary,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )

                DropdownMenu(
                    containerColor = TraktTheme.colors.dialogContainer,
                    shape = RoundedCornerShape(20.dp),
                    expanded = menuVisible,
                    scrollState = dropdownScrollState,
                    onDismissRequest = {
                        menuVisible = false
                    },
                ) {
                    for (season in seasons) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = seasonTitle(season),
                                    style = TraktTheme.typography.buttonTertiary,
                                    color = when (season) {
                                        selectedSeason -> TraktTheme.colors.textPrimary
                                        else -> TraktTheme.colors.textSecondary
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            },
                            onClick = {
                                menuVisible = false
                                onSeasonClick(season)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun seasonTitle(season: Int): String {
    return when (season) {
        0 -> stringResource(R.string.text_season_specials)
        else -> stringResource(R.string.text_season_number, season)
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewSeasonDropdownHeader() {
    TraktThemePreview {
        SeasonDropdownHeader(
            seasons = persistentListOf(0, 1, 2, 3),
            selectedSeason = 1,
            subtitle = "24 episodes",
            onSeasonClick = {},
        )
    }
}
