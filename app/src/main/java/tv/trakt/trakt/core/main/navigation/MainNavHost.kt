package tv.trakt.trakt.core.main.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import kotlinx.coroutines.launch
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.core.search.model.SearchInput
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.calendar.model.CalendarSource
import tv.trakt.trakt.core.calendar.navigation.navigateToCalendar
import tv.trakt.trakt.core.home.navigation.HomeDestination

@Composable
internal fun MainNavHost(
    navController: NavHostController,
    userId: TraktId?,
    userLoading: Boolean,
    searchInput: SearchInput,
    onSearchLoading: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarState.current

    NavHost(
        startDestination = HomeDestination,
        navController = navController,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(250)) },
        exitTransition = { fadeOut(animationSpec = tween(250)) },
    ) {
        homeScreens(
            controller = navController,
            userId = userId,
            userLoading = userLoading,
            onNavigateToCalendar = { navController.navigateToCalendar(it, CalendarSource.Personal) },
        )
        calendarScreens(navController)
        discoverScreens(navController)
        showsScreens(navController, userId)
        moviesScreens(navController, userId)
        episodesScreens(navController, userId)
        listsScreens(
            controller = navController,
            userId = userId,
            onShowMessage = { message ->
                scope.launch {
                    snackbar.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Short,
                    )
                }
            },
        )
        profileScreens(navController, userId)
        commentsScreens(navController, userId)
        allShowSeasonsScreens(navController, userId)
        mediaHistoryScreens(navController)
        triviaScreens(navController)
        loreScreens(navController)
        recapScreens(navController)
        awardsScreens(navController)
        sentimentScreens(navController)
        allCreditsScreens(navController)
        allSoundtrackScreens(navController)
        peopleScreens(navController)
        searchScreens(
            controller = navController,
            searchInput = searchInput,
            userId = userId,
            onSearchLoading = onSearchLoading,
        )
        settingsScreens(navController)
        streamingsScreens(navController)
        billingScreens(navController)
        userProfileScreens(navController, userId)
        youTubePlayerScreens(navController)
        inReviewScreens(navController)
    }
}
