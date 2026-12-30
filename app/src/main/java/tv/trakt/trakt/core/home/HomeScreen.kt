@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.LocalStartAuthorization
import tv.trakt.trakt.common.Config.WEB_DATA_IMPORT_URL
import tv.trakt.trakt.common.Config.webMonthReviewUrl
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.WhatsNew
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.auth.model.LoginSource
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.calendar.model.CalendarView
import tv.trakt.trakt.core.filters.GlobalFiltersSheet
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedHeaderIcon
import tv.trakt.trakt.core.gettingstarted.ui.LocalGettingStartedHeader
import tv.trakt.trakt.core.home.sections.activity.features.history.HomeHistoryView
import tv.trakt.trakt.core.home.sections.monthreview.HomeMonthReviewView
import tv.trakt.trakt.core.home.sections.nudge.HomeNudgeView
import tv.trakt.trakt.core.home.sections.nudge.HomeNudgeViewModel
import tv.trakt.trakt.core.home.sections.nudge.model.VipNudge
import tv.trakt.trakt.core.home.sections.recommended.HomeRecommendedView
import tv.trakt.trakt.core.home.sections.streaks.HomeStreaksView
import tv.trakt.trakt.core.home.sections.streaks.all.StreaksSheet
import tv.trakt.trakt.core.home.sections.upcoming.HomeUpcomingView
import tv.trakt.trakt.core.home.sections.upnext.HomeUpNextView
import tv.trakt.trakt.core.home.sections.watchlist.HomeWatchlistView
import tv.trakt.trakt.core.home.sections.welcome.banner.HomeWelcomeView
import tv.trakt.trakt.core.today.pill.TodayPill
import tv.trakt.trakt.helpers.ScreenHeaderState
import tv.trakt.trakt.helpers.rememberHeaderState
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.headerbar.HeaderBar
import tv.trakt.trakt.ui.components.whatsnew.WhatsNewSheet
import tv.trakt.trakt.ui.components.yir.YearInReviewCompactBanner
import tv.trakt.trakt.ui.theme.TraktTheme

private val YearInReviewBottomOverlap = 12.dp

@Composable
internal fun HomeScreen(
    viewModel: HomeViewModel,
    nudgeViewModel: HomeNudgeViewModel,
    userLoading: Boolean,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateToEpisode: (showId: TraktId, episode: Episode) -> Unit,
    onNavigateToAllUpNext: () -> Unit,
    onNavigateToAllWatchlist: () -> Unit,
    onNavigateToAllPersonal: () -> Unit,
    onNavigateToTodayOverview: () -> Unit,
    onNavigateToAllRecommended: () -> Unit,
    onNavigateToPerson: (Person) -> Unit,
    onNavigateToVip: (VipUpsellSource) -> Unit,
    onNavigateToCalendar: (CalendarView) -> Unit,
    onNavigateToToday: (groupKey: String) -> Unit,
) {
    val startAuthorization = LocalStartAuthorization.current

    val state by viewModel.state.collectAsStateWithLifecycle()
    val nudgeState by nudgeViewModel.state.collectAsStateWithLifecycle()

    var filtersSheet by remember { mutableStateOf(false) }
    var streaksSheet by remember { mutableStateOf(false) }
    var whatsNewSheet by remember { mutableStateOf<WhatsNew?>(null) }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshMonthReview()
        nudgeViewModel.refresh()
        onPauseOrDispose {}
    }

    HomeScreenContent(
        state = state,
        nudge = nudgeState.nudge,
        userLoading = userLoading,
        onShowClick = onNavigateToShow,
        onShowsClick = {
            when {
                userLoading -> return@HomeScreenContent
                state.user.user != null -> onNavigateToDiscover()
                else -> startAuthorization(LoginSource.Gated)
            }
        },
        onMoviesClick = {
            when {
                userLoading -> return@HomeScreenContent
                state.user.user != null -> onNavigateToDiscover()
                else -> startAuthorization(LoginSource.Gated)
            }
        },
        onMovieClick = onNavigateToMovie,
        onListClick = onNavigateToList,
        onEpisodeClick = onNavigateToEpisode,
        onMoreUpNextClick = onNavigateToAllUpNext,
        onMoreWatchlistClick = onNavigateToAllWatchlist,
        onMorePersonalClick = onNavigateToAllPersonal,
        onTodayViewAllClick = onNavigateToTodayOverview,
        onMoreRecommendedClick = onNavigateToAllRecommended,
        onPersonClick = onNavigateToPerson,
        onCalendarClick = { onNavigateToCalendar(state.calendarView) },
        onVipClick = onNavigateToVip,
        onVipSeen = viewModel::onVipUpsellSeen,
        onTodayClick = onNavigateToToday,
        onStreakClick = {
            streaksSheet = true
        },
        onFiltersClick = {
            filtersSheet = true
        },
        onWhatsNewClick = {
            state.whatsNew?.let {
                whatsNewSheet = it
                viewModel.dismissWhatsNew(it.id)
            }
        },
        onDismissWelcomeClick = viewModel::dismissWelcomeBanner,
        onYearInReviewClick = viewModel::openYearInReview,
        onMonthReviewClick = viewModel::openMonthReview,
        onDismissMonthReviewClick = viewModel::dismissMonthReview,
        onDismissNudgeClick = nudgeViewModel::dismissNudge,
        onNudgeShown = nudgeViewModel::onNudgeShown,
        onNudgeSeen = nudgeViewModel::onVipUpsellSeen,
    )

    GlobalFiltersSheet(
        active = filtersSheet,
        onDismiss = {
            filtersSheet = false
        },
    )

    StreaksSheet(
        visible = streaksSheet,
        onDismiss = {
            streaksSheet = false
        },
    )

    WhatsNewSheet(
        data = whatsNewSheet,
        onDismiss = {
            whatsNewSheet = null
        },
    )
}

@Composable
private fun HomeScreenContent(
    state: HomeState,
    userLoading: Boolean,
    modifier: Modifier = Modifier,
    nudge: VipNudge? = null,
    onMoreUpNextClick: () -> Unit = {},
    onMoreWatchlistClick: () -> Unit = {},
    onMorePersonalClick: () -> Unit = {},
    onTodayViewAllClick: () -> Unit = {},
    onMoreRecommendedClick: () -> Unit = {},
    onPersonClick: (Person) -> Unit = {},
    onShowClick: (TraktId) -> Unit = {},
    onShowsClick: () -> Unit = {},
    onMoviesClick: () -> Unit = {},
    onMovieClick: (TraktId) -> Unit = {},
    onListClick: (CustomList) -> Unit = {},
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit = { _, _ -> },
    onVipClick: (VipUpsellSource) -> Unit = {},
    onVipSeen: (VipUpsellSource) -> Unit = {},
    onCalendarClick: () -> Unit = {},
    onStreakClick: () -> Unit = {},
    onFiltersClick: () -> Unit = {},
    onWhatsNewClick: () -> Unit = {},
    onTodayClick: (groupKey: String) -> Unit = {},
    onDismissWelcomeClick: () -> Unit = {},
    onYearInReviewClick: () -> Unit = {},
    onMonthReviewClick: (target: String) -> Unit = {},
    onDismissMonthReviewClick: () -> Unit = {},
    onDismissNudgeClick: () -> Unit = {},
    onNudgeShown: () -> Unit = {},
    onNudgeSeen: () -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    val headerState = rememberHeaderState()
    val lazyListState = rememberLazyListState()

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
        var bannerVisible by remember { mutableStateOf(false) }
        LaunchedEffect(state.welcomeBanner) {
            bannerVisible = state.welcomeBanner
        }

        ScrollableBackdropImage(
            scrollState = lazyListState,
        )

        LazyColumn(
            state = lazyListState,
            cacheWindow = rememberCacheWindow(0.5F),
            overscrollEffect = null,
            verticalArrangement = spacedBy(TraktTheme.spacing.mainSectionVerticalSpace),
            contentPadding = listPadding,
        ) {
            val yearInReviewUrl = state.yearInReviewUrl
            if (yearInReviewUrl != null) {
                item(key = "year_in_review") {
                    YearInReviewCompactBanner(
                        onClick = {
                            uriHandler.openUri(yearInReviewUrl)
                            onYearInReviewClick()
                        },
                        modifier = Modifier
                            .padding(sectionPadding)
                            .fillMaxWidth()
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints)
                                val height = placeable.height - YearInReviewBottomOverlap.roundToPx()
                                layout(placeable.width, height.coerceAtLeast(0)) {
                                    placeable.place(0, 0)
                                }
                            }
                            // A fade-in renders the item offscreen at its bounds, cutting off the overlap until it ends.
                            .animateItem(fadeInSpec = null),
                    )
                }
            }

            if (state.welcomeBanner) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = tween(250))
                            .padding(sectionPadding),
                    ) {
                        if (bannerVisible) {
                            HomeWelcomeView(
                                isVip = state.user.user?.isVip == true,
                                onDiscoverClick = onShowsClick,
                                onImportClick = { uriHandler.openUri(WEB_DATA_IMPORT_URL) },
                                onDismissClick = onDismissWelcomeClick,
                                onVipClick = onVipClick,
                                onVipSeen = onVipSeen,
                            )
                        }
                    }
                }
            }

            if (nudge != null && !state.welcomeBanner) {
                item(key = "vip_nudge") {
                    HomeNudgeView(
                        nudge = nudge,
                        onClick = { onVipClick(VipUpsellSource.HomeNudge) },
                        onDismissClick = onDismissNudgeClick,
                        onShown = onNudgeShown,
                        onSeen = onNudgeSeen,
                        modifier = Modifier
                            .padding(sectionPadding)
                            .animateItem(),
                    )
                }
            }

            val monthReview = state.monthReview
            val userSlug = state.user.user?.ids?.slug?.value
            if (monthReview != null && userSlug != null) {
                item(key = "month_review") {
                    HomeMonthReviewView(
                        month = monthReview,
                        posters = state.monthReviewPosters,
                        onClick = {
                            uriHandler.openUri(
                                webMonthReviewUrl(
                                    user = userSlug,
                                    month = monthReview.monthValue,
                                    year = monthReview.year,
                                ),
                            )
                            onMonthReviewClick("/users/me/mir/${monthReview.year}/${monthReview.monthValue}")
                        },
                        onDismissClick = onDismissMonthReviewClick,
                        modifier = Modifier
                            .padding(sectionPadding)
                            .animateItem(),
                    )
                }
            }

            item {
                HomeUpNextView(
                    headerPadding = sectionPadding,
                    contentPadding = sectionPadding,
                    onShowClick = onShowClick,
                    onMovieClick = onMovieClick,
                    onShowsClick = onShowsClick,
                    onMoviesClick = onMoviesClick,
                    onEpisodeClick = onEpisodeClick,
                    onMoreClick = onMoreUpNextClick,
                )
            }

            item {
                HomeWatchlistView(
                    headerPadding = sectionPadding,
                    contentPadding = sectionPadding,
                    onShowClick = onShowClick,
                    onShowsClick = onShowsClick,
                    onMovieClick = onMovieClick,
                    onMoviesClick = onMoviesClick,
                    onListClick = onListClick,
                    onMoreClick = onMoreWatchlistClick,
                )
            }

            if (state.user.user != null) {
                item {
                    HomeStreaksView(
                        onClick = onStreakClick,
                        modifier = Modifier.padding(sectionPadding),
                    )
                }
            }

            item {
                HomeUpcomingView(
                    headerPadding = sectionPadding,
                    contentPadding = sectionPadding,
                    onShowClick = onShowClick,
                    onShowsClick = onShowsClick,
                    onMoviesClick = onMoviesClick,
                    onEpisodeClick = onEpisodeClick,
                    onMovieClick = onMovieClick,
                    onListClick = onListClick,
                    onCalendarClick = onCalendarClick,
                )
            }

            if (state.user.user != null) {
                item {
                    HomeRecommendedView(
                        viewModel = koinViewModel(),
                        collection = state.collection,
                        headerPadding = sectionPadding,
                        contentPadding = sectionPadding,
                        onShowClick = onShowClick,
                        onMovieClick = onMovieClick,
                        onListClick = onListClick,
                        onPersonClick = onPersonClick,
                        onMoreClick = onMoreRecommendedClick,
                        onEmptyClick = onShowsClick,
                        onVipClick = { onVipClick(VipUpsellSource.RecommendationReasons) },
                    )
                }
            }

            if (state.user.user != null) {
                item {
                    HomeHistoryView(
                        headerPadding = sectionPadding,
                        contentPadding = sectionPadding,
                        onShowClick = onShowClick,
                        onEpisodeClick = onEpisodeClick,
                        onMovieClick = onMovieClick,
                        onMoreClick = onMorePersonalClick,
                    )
                }
            }
        }

        HomeScreenHeader(
            state = state,
            headerState = headerState,
            userLoading = userLoading,
            isScrolledToTop = isScrolledToTop,
            onVipClick = { onVipClick(VipUpsellSource.NavbarMobile) },
            onVipSeen = { onVipSeen(VipUpsellSource.NavbarMobile) },
            onFiltersClick = onFiltersClick,
            onWhatsNewClick = onWhatsNewClick,
            onTodayClick = onTodayClick,
            onTodayViewAllClick = onTodayViewAllClick,
        )
    }
}

@Composable
private fun HomeScreenHeader(
    state: HomeState,
    headerState: ScreenHeaderState,
    userLoading: Boolean,
    isScrolledToTop: Boolean,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
    onFiltersClick: () -> Unit,
    onWhatsNewClick: () -> Unit,
    onTodayClick: (groupKey: String) -> Unit,
    onTodayViewAllClick: () -> Unit,
) {
    val [userLoaded, userLoggedIn] = remember(state.user) {
        val userLoaded = state.user.loading == Done
        val userLoggedIn = state.user.user != null
        userLoaded to userLoggedIn
    }
    val gettingStarted = LocalGettingStartedHeader.current

    HeaderBar(
        containerAlpha = if (headerState.scrolled && !isScrolledToTop) 0.98F else 0F,
        showLogin = userLoaded && !userLoggedIn,
        showVip = userLoggedIn && state.user.user?.isVip == false,
        showFilters = userLoggedIn,
        showWhatsNew = state.whatsNew != null,
        userLoading = userLoading,
        todayContent = {
            if (userLoggedIn) {
                if (gettingStarted != null) {
                    GettingStartedHeaderIcon(header = gettingStarted)
                } else {
                    TodayPill(
                        onClick = onTodayClick,
                        onViewAllClick = onTodayViewAllClick,
                    )
                }
            }
        },
        onVipSeen = onVipSeen,
        onVipClick = onVipClick,
        onFilterClick = onFiltersClick,
        onWhatsNewClick = onWhatsNewClick,
        modifier = Modifier.offset {
            IntOffset(0, headerState.connection.barOffset.fastRoundToInt())
        },
    )
}

@Preview(
    device = "id:pixel_9",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        HomeScreenContent(
            state = HomeState(),
            userLoading = false,
        )
    }
}
