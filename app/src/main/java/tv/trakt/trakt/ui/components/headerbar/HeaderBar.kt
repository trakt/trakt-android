package tv.trakt.trakt.ui.components.headerbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.LocalStartAuthorization
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.ui.theme.colors.HalloweenDarkColors
import tv.trakt.trakt.core.auth.model.LoginSource
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedHeader
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedHeaderIcon
import tv.trakt.trakt.core.today.pill.TodayPillContent
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.HeaderButtonHeight
import tv.trakt.trakt.ui.components.MediaFilterIcon
import tv.trakt.trakt.ui.components.MediaModeButtons
import tv.trakt.trakt.ui.components.buttons.TertiaryButton
import tv.trakt.trakt.ui.components.seasonal.SeasonalThemeIcon
import tv.trakt.trakt.ui.components.vip.VipChip
import tv.trakt.trakt.ui.components.vip.onUpsellSeen
import tv.trakt.trakt.ui.components.whatsnew.WhatsNewIcon
import tv.trakt.trakt.ui.theme.LocalSeasonalFiltersEnabled
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.model.SeasonalTheme

private const val DISABLED_FILTERS_ALPHA = 0.4F
private const val MAX_HEADER_ACTIONS = 3

@Composable
internal fun HeaderBar(
    modifier: Modifier = Modifier,
    containerColor: Color = TraktTheme.colors.navigationHeaderContainer,
    containerAlpha: Float = 0.98F,
    showFilters: Boolean = false,
    filtersEnabled: Boolean = true,
    showSeason: Boolean = false,
    showProfile: Boolean = true,
    showLogin: Boolean = false,
    showVip: Boolean = false,
    showWhatsNew: Boolean = false,
    userLoading: Boolean = false,
    todayContent: (@Composable () -> Unit)? = null,
    leadingActions: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    onVipSeen: (() -> Unit)? = null,
    onVipClick: () -> Unit = {},
    onFilterClick: () -> Unit = {},
    onWhatsNewClick: () -> Unit = {},
) {
    if (LocalInspectionMode.current) {
        HeaderBar(
            modifier = modifier,
            containerColor = containerColor,
            containerAlpha = containerAlpha,
            filter = GlobalFilter.Default,
            showProfile = showProfile,
            showLogin = showLogin,
            showVip = showVip,
            showFilters = showFilters,
            filtersEnabled = filtersEnabled,
            showWhatsNew = showWhatsNew,
            userLoading = userLoading,
            todayContent = todayContent,
            leadingActions = leadingActions,
            actions = actions,
        )
        return
    }

    val viewModel: HeaderBarViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val seasonEnabled = LocalSeasonalFiltersEnabled.current

    HeaderBar(
        modifier = modifier,
        containerColor = containerColor,
        containerAlpha = containerAlpha,
        filter = state.filter,
        showProfile = showProfile,
        showLogin = showLogin,
        showVip = showVip,
        showFilters = showFilters,
        filtersEnabled = filtersEnabled,
        showWhatsNew = showWhatsNew,
        season = state.season.takeIf { showSeason },
        seasonEnabled = seasonEnabled,
        userLoading = userLoading,
        todayContent = todayContent,
        leadingActions = leadingActions,
        actions = actions,
        onVipSeen = onVipSeen,
        onVipClick = onVipClick,
        onFilterClick = onFilterClick,
        onWhatsNewClick = onWhatsNewClick,
        onSeasonClick = { viewModel.setSeasonEnabled(!seasonEnabled) },
        onMediaModeSelect = viewModel::setMediaMode,
    )
}

@Composable
private fun HeaderBar(
    modifier: Modifier = Modifier,
    containerColor: Color = TraktTheme.colors.navigationHeaderContainer,
    containerAlpha: Float = 0.98F,
    filter: GlobalFilter,
    showProfile: Boolean = true,
    showLogin: Boolean = false,
    showVip: Boolean = false,
    showFilters: Boolean = false,
    filtersEnabled: Boolean = true,
    showWhatsNew: Boolean = false,
    season: SeasonalTheme? = null,
    seasonEnabled: Boolean = false,
    userLoading: Boolean = false,
    todayContent: (@Composable () -> Unit)? = null,
    leadingActions: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    onMediaModeSelect: (MediaMode) -> Unit = {},
    onVipSeen: (() -> Unit)? = null,
    onVipClick: () -> Unit = {},
    onFilterClick: () -> Unit = {},
    onWhatsNewClick: () -> Unit = {},
    onSeasonClick: () -> Unit = {},
) {
    val startAuthorization = LocalStartAuthorization.current
    val profile = LocalHeaderProfile.current.takeIf { showProfile }
    val actionCount = listOf(
        todayContent != null,
        leadingActions != null,
        season != null,
        showWhatsNew,
        showFilters,
        actions != null,
    ).count { it }

    val headerBarHeight = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding()
        .plus(TraktTheme.size.navigationHeaderHeight)

    val animatedContainerAlpha by animateFloatAsState(
        targetValue = containerAlpha,
        animationSpec = tween(),
    )

    Box(
        modifier = modifier
            .height(headerBarHeight)
            .clip(
                RoundedCornerShape(
                    bottomStart = 24.dp,
                    bottomEnd = 24.dp,
                ),
            )
            .background(containerColor.copy(alpha = animatedContainerAlpha)),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = TraktTheme.spacing.mainPageHorizontalSpace,
                    end = TraktTheme.spacing.mainPageHorizontalSpace,
                    bottom = TraktTheme.spacing.mainPageHorizontalSpace,
                )
                .sizeIn(minHeight = HeaderButtonHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!showLogin) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1F)
                        .padding(end = 8.dp),
                ) {
                    if (profile != null) {
                        HeaderProfileIcon(
                            profile = profile,
                            size = HeaderButtonHeight,
                        )
                    }
                    MediaModeButtons(
                        mode = filter.mode,
                        onModeSelect = onMediaModeSelect,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (showLogin) {
                    TertiaryButton(
                        text = stringResource(R.string.button_text_login),
                        icon = painterResource(R.drawable.ic_trakt_icon),
                        height = HeaderButtonHeight,
                        loading = userLoading,
                        enabled = !userLoading,
                        onClick = { startAuthorization(LoginSource.HeaderBar) },
                    )
                } else if (showVip && actionCount < MAX_HEADER_ACTIONS) {
                    VipChip(
                        modifier = onVipSeen?.let { Modifier.onUpsellSeen(it) } ?: Modifier,
                        onClick = onVipClick,
                    )
                }

                todayContent?.invoke()

                leadingActions?.invoke()

                if (season != null) {
                    SeasonalThemeIcon(
                        season = season,
                        enabled = seasonEnabled,
                        onClick = onSeasonClick,
                        modifier = Modifier.padding(
                            when (season) {
                                SeasonalTheme.NewYear -> 0.dp
                                else -> 4.dp
                            },
                        ),
                    )
                }

                if (showWhatsNew) {
                    WhatsNewIcon(
                        onClick = onWhatsNewClick,
                    )
                }

                if (showFilters) {
                    MediaFilterIcon(
                        active = filter.isActive,
                        enabled = filtersEnabled,
                        onClick = onFilterClick,
                        modifier = Modifier.alpha(if (filtersEnabled) 1F else DISABLED_FILTERS_ALPHA),
                    )
                }

                actions?.invoke()
            }
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun Preview() {
    TraktTheme {
        HeaderBar(
            filter = GlobalFilter.Default,
            showVip = true,
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun Preview2() {
    TraktTheme {
        HeaderBar(
            showLogin = true,
            filter = GlobalFilter.Default,
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun Preview4() {
    TraktTheme {
        HeaderBar(
            filter = GlobalFilter.Default.copy(
                hideWatched = true,
            ),
            showVip = true,
            showFilters = true,
            showWhatsNew = false,
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun Preview5() {
    TraktTheme(colors = HalloweenDarkColors) {
        HeaderBar(
            filter = GlobalFilter.Default,
            showVip = true,
            showFilters = true,
            season = SeasonalTheme.Halloween,
            seasonEnabled = true,
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun Preview6() {
    TraktTheme {
        HeaderBar(
            filter = GlobalFilter.Default,
            showVip = true,
            showFilters = true,
            season = SeasonalTheme.Halloween,
            seasonEnabled = false,
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun PreviewToday() {
    TraktTheme {
        HeaderBar(
            filter = GlobalFilter.Default,
            showFilters = true,
            todayContent = {
                TodayPillContent(
                    posters = persistentListOf("a", "b"),
                    unseenCount = 7,
                    onClick = {},
                )
            },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewAllActions() {
    TraktThemePreview {
        HeaderBar(
            modifier = Modifier.width(400.dp),
            filter = GlobalFilter.Default.copy(
                hideWatched = true,
            ),
            showVip = true,
            showFilters = true,
            showWhatsNew = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewLoginLoading() {
    TraktThemePreview {
        HeaderBar(
            modifier = Modifier.width(400.dp),
            filter = GlobalFilter.Default,
            showLogin = true,
            userLoading = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewShowsMode() {
    TraktThemePreview {
        HeaderBar(
            modifier = Modifier.width(400.dp),
            filter = GlobalFilter.Default.copy(
                mode = MediaMode.Shows,
            ),
            showFilters = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewMoviesMode() {
    TraktThemePreview {
        HeaderBar(
            modifier = Modifier.width(400.dp),
            filter = GlobalFilter.Default.copy(
                mode = MediaMode.Movies,
            ),
            showFilters = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewGettingStarted() {
    TraktThemePreview {
        HeaderBar(
            modifier = Modifier.width(400.dp),
            filter = GlobalFilter.Default,
            showFilters = true,
            showWhatsNew = true,
            todayContent = {
                GettingStartedHeaderIcon(
                    header = GettingStartedHeader(
                        done = 2,
                        total = 5,
                        skipped = 1,
                        onClick = {},
                    ),
                )
            },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewTransparent() {
    TraktThemePreview {
        HeaderBar(
            modifier = Modifier.width(400.dp),
            filter = GlobalFilter.Default,
            containerAlpha = 0F,
            showVip = true,
            showFilters = true,
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun PreviewChristmas() {
    TraktTheme(colors = SeasonalTheme.Christmas.darkColors) {
        HeaderBar(
            filter = GlobalFilter.Default,
            showFilters = true,
            season = SeasonalTheme.Christmas,
            seasonEnabled = true,
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun PreviewNewYear() {
    TraktTheme(colors = SeasonalTheme.NewYear.darkColors) {
        HeaderBar(
            filter = GlobalFilter.Default,
            showFilters = true,
            season = SeasonalTheme.NewYear,
            seasonEnabled = true,
        )
    }
}

@Preview(widthDp = 360)
@Composable
private fun PreviewProfileNarrow() {
    PreviewProfile(showProfile = true)
}

@Preview(widthDp = 412)
@Composable
private fun PreviewProfileHidden() {
    PreviewProfile(showProfile = false)
}

@Composable
private fun PreviewProfile(showProfile: Boolean) {
    TraktTheme {
        CompositionLocalProvider(
            LocalHeaderProfile provides HeaderProfile(
                user = PreviewData.user1,
                onClick = {},
            ),
        ) {
            HeaderBar(
                filter = GlobalFilter.Default,
                showFilters = true,
                showProfile = showProfile,
                showWhatsNew = showProfile,
                todayContent = {
                    TodayPillContent(
                        posters = persistentListOf("a", "b"),
                        unseenCount = 3,
                        onClick = {},
                    )
                },
            )
        }
    }
}
