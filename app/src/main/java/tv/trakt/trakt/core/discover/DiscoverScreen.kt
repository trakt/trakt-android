@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.calendar.model.CalendarView
import tv.trakt.trakt.core.discover.sections.anticipated.DiscoverAnticipatedView
import tv.trakt.trakt.core.discover.sections.popular.DiscoverPopularView
import tv.trakt.trakt.core.discover.sections.releases.DiscoverReleasesView
import tv.trakt.trakt.core.discover.sections.trending.DiscoverTrendingView
import tv.trakt.trakt.core.filters.GlobalFiltersSheet
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedHeaderIcon
import tv.trakt.trakt.core.gettingstarted.ui.LocalGettingStartedHeader
import tv.trakt.trakt.helpers.ScreenHeaderState
import tv.trakt.trakt.helpers.rememberHeaderState
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.HintIcon
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.headerbar.HeaderBar
import tv.trakt.trakt.ui.theme.LocalSeasonalFiltersEnabled
import tv.trakt.trakt.ui.theme.LocalSeasonalTheme
import tv.trakt.trakt.ui.theme.TraktTheme

private val MIXTAPE_ICON_SIZE = 24.dp

@Composable
internal fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateToEpisode: (showId: TraktId, episode: Episode) -> Unit,
    onNavigateToAllTrending: () -> Unit,
    onNavigateToAllPopular: () -> Unit,
    onNavigateToAllAnticipated: () -> Unit,
    onNavigateToAllReleases: (CalendarView) -> Unit,
    onNavigateToVip: () -> Unit,
    onNavigateToMixtape: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var filtersSheet by remember { mutableStateOf(false) }

    DiscoverScreen(
        state = state,
        onShowClick = onNavigateToShow,
        onMovieClick = onNavigateToMovie,
        onListClick = onNavigateToList,
        onEpisodeClick = onNavigateToEpisode,
        onMoreTrendingClick = onNavigateToAllTrending,
        onMorePopularClick = onNavigateToAllPopular,
        onMoreAnticipatedClick = onNavigateToAllAnticipated,
        onMoreReleasesClick = { onNavigateToAllReleases(state.releasesView) },
        onVipClick = onNavigateToVip,
        onMixtapeClick = onNavigateToMixtape,
        onVipSeen = viewModel::onVipUpsellSeen,
        onFiltersClick = {
            filtersSheet = true
        },
    )

    GlobalFiltersSheet(
        active = filtersSheet,
        onDismiss = {
            filtersSheet = false
        },
    )
}

@Composable
private fun DiscoverScreen(
    state: DiscoverState,
    modifier: Modifier = Modifier,
    onShowClick: (TraktId) -> Unit,
    onMovieClick: (TraktId) -> Unit = {},
    onListClick: (CustomList) -> Unit = {},
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit = { _, _ -> },
    onMoreTrendingClick: () -> Unit = {},
    onMorePopularClick: () -> Unit = {},
    onMoreAnticipatedClick: () -> Unit = {},
    onMoreReleasesClick: () -> Unit = {},
    onVipClick: () -> Unit = {},
    onMixtapeClick: () -> Unit = {},
    onVipSeen: () -> Unit = {},
    onFiltersClick: () -> Unit = {},
) {
    val lazyListState = rememberLazyListState()
    val headerState = rememberHeaderState()

    val isScrolledToTop by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex == 0 &&
                lazyListState.firstVisibleItemScrollOffset == 0
        }
    }

    LaunchedEffect(isScrolledToTop) {
        if (isScrolledToTop) {
            headerState.resetScrolled()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary)
            .nestedScroll(headerState.connection),
    ) {
        ScrollableBackdropImage(
            scrollState = lazyListState,
        )

        val listPadding = PaddingValues(
            top = WindowInsets.statusBars.asPaddingValues()
                .calculateTopPadding()
                .plus(TraktTheme.spacing.mainPageTopSpace),
            bottom = WindowInsets.navigationBars.asPaddingValues()
                .calculateBottomPadding()
                .plus(TraktTheme.size.navigationBarHeight)
                .plus(TraktTheme.spacing.mainPageBottomSpace),
        )

        val sectionPadding = PaddingValues(
            start = TraktTheme.spacing.mainPageHorizontalSpace,
            end = TraktTheme.spacing.mainPageHorizontalSpace,
        )

        LazyColumn(
            state = lazyListState,
            overscrollEffect = null,
            verticalArrangement = spacedBy(TraktTheme.spacing.mainSectionVerticalSpace),
            contentPadding = listPadding,
        ) {
            item {
                DiscoverTrendingView(
                    viewModel = koinViewModel(
                        key = DiscoverSection.Trending.name,
                        parameters = { parametersOf(DiscoverSection.Trending) },
                    ),
                    collection = state.collection,
                    headerPadding = sectionPadding,
                    contentPadding = sectionPadding,
                    onShowClick = onShowClick,
                    onMovieClick = onMovieClick,
                    onListClick = onListClick,
                    onMoreClick = onMoreTrendingClick,
                )
            }

            item {
                DiscoverReleasesView(
                    viewModel = koinViewModel(),
                    headerPadding = sectionPadding,
                    contentPadding = sectionPadding,
                    onShowClick = onShowClick,
                    onMovieClick = onMovieClick,
                    onListClick = onListClick,
                    onEpisodeClick = onEpisodeClick,
                    onMoreClick = onMoreReleasesClick,
                )
            }

            item {
                DiscoverAnticipatedView(
                    viewModel = koinViewModel(
                        key = DiscoverSection.Anticipated.name,
                        parameters = { parametersOf(DiscoverSection.Anticipated) },
                    ),
                    collection = state.collection,
                    headerPadding = sectionPadding,
                    contentPadding = sectionPadding,
                    onShowClick = onShowClick,
                    onMovieClick = onMovieClick,
                    onListClick = onListClick,
                    onMoreClick = onMoreAnticipatedClick,
                )
            }

            item {
                DiscoverPopularView(
                    viewModel = koinViewModel(
                        key = DiscoverSection.Popular.name,
                        parameters = { parametersOf(DiscoverSection.Popular) },
                    ),
                    collection = state.collection,
                    headerPadding = sectionPadding,
                    contentPadding = sectionPadding,
                    onShowClick = onShowClick,
                    onMovieClick = onMovieClick,
                    onListClick = onListClick,
                    onMoreClick = onMorePopularClick,
                )
            }
        }

        ScreenHeader(
            state = state,
            headerState = headerState,
            isScrolledToTop = isScrolledToTop,
            onVipClick = onVipClick,
            onVipSeen = onVipSeen,
            onFiltersClick = onFiltersClick,
            onMixtapeClick = onMixtapeClick,
        )
    }
}

@Composable
private fun ScreenHeader(
    state: DiscoverState,
    headerState: ScreenHeaderState,
    isScrolledToTop: Boolean,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
    onFiltersClick: () -> Unit,
    onMixtapeClick: () -> Unit,
) {
    val userState = remember(state.user) {
        val loadingDone = state.user.loading == Done
        val userNotNull = state.user.user != null
        loadingDone to userNotNull
    }
    val gettingStarted = LocalGettingStartedHeader.current
    val seasonalFiltersOn = LocalSeasonalTheme.current != null && LocalSeasonalFiltersEnabled.current

    HeaderBar(
        containerAlpha = if (headerState.scrolled && !isScrolledToTop) 0.98F else 0F,
        showLogin = userState.first && !userState.second,
        showVip = userState.second && state.user.user?.isVip == false,
        showFilters = true,
        filtersEnabled = !seasonalFiltersOn,
        showSeason = true,
        onVipSeen = onVipSeen,
        onVipClick = onVipClick,
        onFilterClick = onFiltersClick,
        leadingActions = if (userState.second && gettingStarted != null) {
            { GettingStartedHeaderIcon(header = gettingStarted) }
        } else if (userState.second) {
            {
                HintIcon(
                    painter = painterResource(R.drawable.ic_mixtape),
                    attention = state.mixtapeHint,
                    size = MIXTAPE_ICON_SIZE,
                    modifier = Modifier
                        .padding(start = 6.dp, end = 4.dp)
                        .onClick(onClick = onMixtapeClick),
                )
            }
        } else {
            null
        },
        modifier = Modifier.offset {
            IntOffset(0, headerState.connection.barOffset.fastRoundToInt())
        },
    )
}

@Preview(
    device = "id:pixel_6",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        DiscoverScreen(
            state = DiscoverState(),
            onShowClick = {},
        )
    }
}
