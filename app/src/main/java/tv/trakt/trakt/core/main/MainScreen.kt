@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.main

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.BottomCenter
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.Lifecycle.Event.ON_RESUME
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.LocalBottomBarVisibility
import tv.trakt.trakt.LocalRatePromptVisibility
import tv.trakt.trakt.LocalRatePromptWatchedSince
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.LocalStartAuthorization
import tv.trakt.trakt.LocalWatchlistPromptState
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.core.applinks.AppLinkViewModel
import tv.trakt.trakt.core.auth.model.LoginSource
import tv.trakt.trakt.core.checkin.model.CheckInState
import tv.trakt.trakt.core.checkin.model.CheckInState.ActiveEpisode
import tv.trakt.trakt.core.checkin.model.CheckInState.ActiveMovie
import tv.trakt.trakt.core.comments.features.details.CommentDetailsSheet
import tv.trakt.trakt.core.comments.features.translation.download.CommentTranslationDownloadSheet
import tv.trakt.trakt.core.discover.navigation.DiscoverDestination
import tv.trakt.trakt.core.gettingstarted.GettingStartedState
import tv.trakt.trakt.core.gettingstarted.GettingStartedViewModel
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedActions
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedHeader
import tv.trakt.trakt.core.gettingstarted.ui.LocalGettingStartedHeader
import tv.trakt.trakt.core.home.navigation.HomeDestination
import tv.trakt.trakt.core.home.sections.activity.features.all.navigation.navigateToAllActivityPersonal
import tv.trakt.trakt.core.inreview.navigation.navigateToInReview
import tv.trakt.trakt.core.inreview.rememberInReviewUriHandler
import tv.trakt.trakt.core.lists.navigation.ListsDestination
import tv.trakt.trakt.core.lists.sections.watchlist.features.all.navigation.navigateToWatchlist
import tv.trakt.trakt.core.main.navigation.MainNavHost
import tv.trakt.trakt.core.main.navigation.navigateToMainDestination
import tv.trakt.trakt.core.main.ui.bottombar.MainBottomBar
import tv.trakt.trakt.core.main.ui.inputhold.MainInputHoldView
import tv.trakt.trakt.core.main.ui.locked.LockedAccountView
import tv.trakt.trakt.core.main.ui.maintenance.MaintenanceView
import tv.trakt.trakt.core.main.ui.offline.OfflineState
import tv.trakt.trakt.core.main.ui.offline.OfflineViewModel
import tv.trakt.trakt.core.main.ui.playstore.LaunchedAppReview
import tv.trakt.trakt.core.main.ui.playstore.LaunchedAppUpdate
import tv.trakt.trakt.core.main.ui.playstore.LaunchedInstallPrompt
import tv.trakt.trakt.core.main.ui.seasonal.SeasonalSplashView
import tv.trakt.trakt.core.main.ui.yir.MainYearInReviewView
import tv.trakt.trakt.core.mixtape.navigation.LocalStartMixtape
import tv.trakt.trakt.core.mixtape.navigation.MIXTAPE_SOURCE_POSTER_MENU
import tv.trakt.trakt.core.mixtape.navigation.navigateToMixtape
import tv.trakt.trakt.core.people.follow.castcrew.navigation.navigateToCastCrew
import tv.trakt.trakt.core.people.follow.ui.LocalOpenCastCrew
import tv.trakt.trakt.core.profile.navigation.ProfileDestination
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia.MovieMedia
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia.ShowMedia
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptState
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptState.UnratedMedia
import tv.trakt.trakt.core.ratings.rateprompt.model.watchedSince
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.core.share.panel.SharePanelSheet
import tv.trakt.trakt.core.summary.episodes.navigation.navigateToEpisode
import tv.trakt.trakt.core.summary.movies.navigation.navigateToMovie
import tv.trakt.trakt.core.summary.shows.navigation.navigateToShow
import tv.trakt.trakt.core.vipveteran.model.LocalUserTierState
import tv.trakt.trakt.core.welcome.WelcomeScreen
import tv.trakt.trakt.core.welcome.onboarding.OnboardingScreen
import tv.trakt.trakt.ui.components.headerbar.HeaderProfile
import tv.trakt.trakt.ui.components.headerbar.LocalHeaderProfile
import tv.trakt.trakt.ui.components.seasonal.SeasonalDecor
import tv.trakt.trakt.ui.snackbar.MainSnackbarHost
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.WithoutSeasonalTheme

private const val GETTING_STARTED_SHARE_SOURCE = "getting_started"

@Composable
internal fun MainScreen(
    viewModel: MainViewModel,
    appLinkViewModel: AppLinkViewModel,
    offlineViewModel: OfflineViewModel,
    modifier: Modifier = Modifier,
    intent: Intent? = null,
    newIntent: MutableState<Intent?>? = null,
    gettingStartedViewModel: GettingStartedViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appLinkState by appLinkViewModel.state.collectAsStateWithLifecycle()
    val offlineState by offlineViewModel.state.collectAsStateWithLifecycle()
    val gettingStartedState by gettingStartedViewModel.state.collectAsStateWithLifecycle()
    var appLinkComment by remember { mutableStateOf<Comment?>(null) }

    val scope = rememberCoroutineScope()

    val navController = rememberNavController()
    val currentDestination = navController
        .currentBackStackEntryFlow
        .collectAsStateWithLifecycle(initialValue = null)

    val searchState = rememberSearchState(currentDestination.value?.destination)
    val inReviewUriHandler = rememberInReviewUriHandler(
        slurm = state.user?.settings?.slurm,
        onInReviewClick = navController::navigateToInReview,
    )

    LifecycleEventEffect(ON_RESUME) {
        viewModel.loadData()
        viewModel.loadCheckIn()
        viewModel.loadNotifications()
        viewModel.loadYearInReview()
        offlineViewModel.restoreSyncFailures()
    }

    LaunchedMainEffects(
        state = state,
        offlineSyncResult = offlineState.syncResult,
        navController = navController,
        onClearLoadingUser = viewModel::clearLoadingUser,
        onClearPaywall = viewModel::clearPaywall,
        onClearError = viewModel::clearError,
        onConsumeSyncResult = offlineViewModel::consumeSyncResult,
    )

    LaunchedAppLinkEvents(
        events = appLinkViewModel.events,
        welcomeActive = state.welcome.isActive,
        currentUserId = state.user?.ids?.trakt,
        navController = navController,
        onOpenComment = { appLinkComment = it },
    )

    LaunchedAppReview(
        review = state.review,
        onDismiss = viewModel::dismissInAppReview,
    )

    LaunchedAppUpdate(
        update = state.update,
        onCompleteUpdate = {
            scope.launch {
                viewModel.completeInAppUpdate()
            }
        },
        onClearUpdate = viewModel::clearInAppUpdate,
        onRefreshUpdate = viewModel::refreshInAppUpdate,
    )

    LaunchedInstallPrompt(
        installPrompt = state.installPrompt,
        welcomeActive = state.welcome.isActive,
        onPrompted = viewModel::dismissInstallPrompt,
    )

    CompositionLocalProvider(LocalUserTierState provides state.userTiers) {
        CommentDetailsSheet(
            comment = appLinkComment,
            onDismiss = { appLinkComment = null },
        )
    }

    val yearInReviewVisible = state.yearInReviewUrl != null &&
        state.user != null &&
        !state.welcome.isActive

    val startMixtape = remember(navController) {
        { type: MediaType, id: TraktId ->
            navController.navigateToMixtape(type = type, pick = id, source = MIXTAPE_SOURCE_POSTER_MENU)
        }
    }

    val gettingStartedActions = remember(gettingStartedViewModel) {
        GettingStartedActions(
            onOpen = gettingStartedViewModel::onOpen,
            onTrack = gettingStartedViewModel::onTrack,
            onStopTracking = gettingStartedViewModel::onStopTracking,
            onSkip = gettingStartedViewModel::onSkip,
            onUndoSkip = gettingStartedViewModel::onUndoSkip,
        )
    }

    var shareTarget by remember { mutableStateOf<ShareTarget?>(null) }
    val openShare = remember { { target: ShareTarget -> shareTarget = target } }
    val openCastCrew = remember(navController) { { navController.navigateToCastCrew() } }

    CompositionLocalProvider(LocalUriHandler provides inReviewUriHandler) {
        LaunchedIntentHandler(
            intent = intent,
            newIntent = newIntent?.value,
            navController = navController,
            currentDestination = currentDestination.value,
            searchState = searchState,
            userLoaded = state.user != null,
            onAppLink = appLinkViewModel::openAppLink,
            onMonthReviewOpen = viewModel::openMonthReviewNotification,
        )

        CompositionLocalProvider(
            LocalUserTierState provides state.userTiers,
            LocalStartMixtape provides startMixtape.takeIf { state.user != null },
            LocalOpenShare provides openShare,
            LocalOpenCastCrew provides openCastCrew,
        ) {
            MainScreenContent(
                modifier = modifier,
                state = state,
                offlineState = offlineState,
                gettingStartedState = gettingStartedState,
                gettingStartedActions = gettingStartedActions,
                searchState = searchState,
                navController = navController,
                currentDestination = currentDestination.value?.destination,
                appLinkLoading = appLinkState.loading.isLoading,
                onDismissWelcome = viewModel::dismissWelcome,
                onDismissCheckIn = viewModel::dismissCheckIn,
            )

            SharePanelSheet(
                target = shareTarget,
                onDismiss = { shareTarget = null },
            )
        }

        SeasonalDecor()

        SeasonalSplashView(
            enabled = state.user != null && !state.welcome.isActive && !yearInReviewVisible,
            onDismissed = {
                navController.navigateToMainDestination(DiscoverDestination)
            },
        )

        MainYearInReviewView(
            visible = yearInReviewVisible,
            url = state.yearInReviewUrl,
            onDismiss = viewModel::dismissYearInReview,
        )
    }

    MainBackHandler(
        navController = navController,
        currentDestination = currentDestination.value?.destination,
        navigationEnabled = !state.welcome.isActive && !yearInReviewVisible,
        appLinkLoading = appLinkState.loading.isLoading,
        yearInReviewVisible = yearInReviewVisible,
        onCancelAppLink = appLinkViewModel::cancelAppLink,
        onDismissYearInReview = viewModel::dismissYearInReview,
    )

    LockedAccountView()
    MaintenanceView()
}

@Composable
private fun MainScreenContent(
    modifier: Modifier,
    state: MainState,
    offlineState: OfflineState,
    gettingStartedState: GettingStartedState,
    gettingStartedActions: GettingStartedActions,
    searchState: MainSearchStateHolder,
    navController: NavHostController,
    currentDestination: NavDestination?,
    appLinkLoading: Boolean,
    onDismissWelcome: () -> Unit = {},
    onDismissCheckIn: () -> Unit = {},
) {
    val localSnackbar = LocalSnackbarState.current
    val watchlistPrompt = LocalWatchlistPromptState.current.currentPrompt
    val localBottomBarVisibility = LocalBottomBarVisibility.current
    val startAuthorization = LocalStartAuthorization.current
    val openShare = LocalOpenShare.current
    var gettingStartedSheetVisible by remember { mutableStateOf(false) }

    val ratePromptMedia = visibleRatePromptMedia(
        ratePrompt = state.ratePrompt,
        isWatchlistCardShown = watchlistPrompt != null,
    )

    val gettingStartedHeader = remember(state.user, gettingStartedState) {
        GettingStartedHeader(
            done = gettingStartedState.doneCount,
            total = gettingStartedState.total,
            skipped = gettingStartedState.skippedCount,
            onClick = {
                gettingStartedActions.onOpen()
                gettingStartedSheetVisible = true
            },
        ).takeIf { state.user != null && gettingStartedState.visible }
    }

    val profileSelected = currentDestination?.hasRoute(ProfileDestination::class) == true
    val headerProfile = remember(state.user, profileSelected, navController, startAuthorization) {
        HeaderProfile(
            user = state.user,
            selected = profileSelected,
            onClick = {
                if (state.user != null) {
                    navController.navigateToMainDestination(ProfileDestination)
                } else {
                    startAuthorization(LoginSource.Gated)
                }
            },
        )
    }

    CompositionLocalProvider(
        LocalGettingStartedHeader provides gettingStartedHeader,
        LocalHeaderProfile provides headerProfile,
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
        ) {
            Crossfade(
                targetState = state.welcome,
                animationSpec = tween(500),
            ) { targetState ->
                when {
                    targetState.welcome -> {
                        WithoutSeasonalTheme {
                            WelcomeScreen(
                                onDismiss = onDismissWelcome,
                            )
                        }
                    }

                    targetState.onboarding -> {
                        WithoutSeasonalTheme {
                            OnboardingScreen(
                                onLogin = startAuthorization,
                            )
                        }
                    }

                    else -> {
                        MainNavHost(
                            navController = navController,
                            userId = state.user?.ids?.trakt,
                            userLoading = state.userLoading.isLoading,
                            searchState = searchState,
                        )

                        MainBottomBar(
                            visible = localBottomBarVisibility.value,
                            state = state,
                            offlineState = offlineState,
                            gettingStartedState = gettingStartedState,
                            gettingStartedActions = gettingStartedActions,
                            gettingStartedSheetVisible = gettingStartedSheetVisible,
                            searchState = searchState,
                            ratePromptMedia = ratePromptMedia,
                            watchlistPrompt = watchlistPrompt,
                            currentDestination = currentDestination,
                            modifier = Modifier.align(BottomCenter),
                            onGettingStartedSheetDismiss = { gettingStartedSheetVisible = false },
                            onGettingStartedStepClick = { step ->
                                gettingStartedSheetVisible = false
                                gettingStartedActions.onTrack(step)
                                when (step) {
                                    GettingStartedStep.Follow -> {
                                        state.user?.let {
                                            openShare(
                                                it.toShareTarget(source = GETTING_STARTED_SHARE_SOURCE, type = "own"),
                                            )
                                        }
                                    }
                                    else -> {
                                        navController.navigateToGettingStartedStep(step)
                                    }
                                }
                            },
                            onRatePromptMediaClick = navController::navigateToRatePromptMedia,
                            onCheckInMediaClick = { navController.navigateToCheckIn(state.checkIn) },
                            onCheckInDismiss = onDismissCheckIn,
                            onMenuSelected = {
                                if (state.user != null || it.destination == HomeDestination) {
                                    navController.navigateToMainDestination(it.destination)
                                } else {
                                    startAuthorization(LoginSource.Gated)
                                }
                            },
                            onMenuReselected = {
                                val onLists = currentDestination?.hasRoute(ListsDestination::class) == true
                                if (onLists && state.user != null) {
                                    navController.navigateToWatchlist()
                                }
                            },
                        )

                        CommentTranslationDownloadSheet()

                        MainSnackbarHost(
                            snackbarHostState = localSnackbar,
                            checkInVisible = state.checkIn?.isActive() == true,
                            ratePromptVisible = ratePromptMedia.isNotEmpty() || watchlistPrompt != null,
                            offlineVisible = offlineState.offline,
                        )

                        MainInputHoldView(
                            destination = currentDestination,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = appLinkLoading,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
            ) {
                AppLinkLoadingMask()
            }
        }
    }
}

@Composable
private fun visibleRatePromptMedia(
    ratePrompt: RatePromptState?,
    isWatchlistCardShown: Boolean,
): List<RatePromptMedia> {
    val visible by LocalRatePromptVisibility.current
    val watchedSince by LocalRatePromptWatchedSince.current

    return when {
        !visible || isWatchlistCardShown -> {
            emptyList()
        }
        else -> {
            (ratePrompt as? UnratedMedia)
                ?.media
                .orEmpty()
                .watchedSince(watchedSince)
        }
    }
}

@Composable
private fun AppLinkLoadingMask() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary.copy(alpha = 0.85F))
            .clickable(
                onClick = {},
                indication = null,
                interactionSource = null,
            ),
    ) {
        FilmProgressIndicator(
            color = TraktTheme.colors.textPrimary,
        )
    }
}

private fun NavHostController.navigateToRatePromptMedia(media: RatePromptMedia) {
    when (media) {
        is MovieMedia -> navigateToMovie(movieId = media.movie.ids.trakt)
        is ShowMedia -> navigateToShow(showId = media.show.ids.trakt)
    }
}

private fun NavHostController.navigateToCheckIn(checkIn: CheckInState?) {
    when (checkIn) {
        is ActiveMovie -> navigateToMovie(movieId = checkIn.movie.ids.trakt)
        is ActiveEpisode -> navigateToEpisode(showId = checkIn.show.ids.trakt, episode = checkIn.episode)
        else -> Unit
    }
}

private fun NavHostController.navigateToGettingStartedStep(step: GettingStartedStep) {
    when (step) {
        GettingStartedStep.Rate -> navigateToAllActivityPersonal(filtersEnabled = false)
        else -> navigateToMainDestination(DiscoverDestination)
    }
}
