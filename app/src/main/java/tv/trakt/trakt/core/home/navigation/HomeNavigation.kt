package tv.trakt.trakt.core.home.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.helpers.extensions.popUpToTop
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.calendar.model.CalendarView
import tv.trakt.trakt.core.home.HomeScreen

@Serializable
internal data object HomeDestination

internal fun NavGraphBuilder.homeScreen(
    userLoading: Boolean,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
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
    onNavigateToList: (CustomList) -> Unit,
) {
    composable<HomeDestination> {
        HomeScreen(
            viewModel = koinViewModel(),
            nudgeViewModel = koinViewModel(),
            userLoading = userLoading,
            onNavigateToShow = onNavigateToShow,
            onNavigateToDiscover = onNavigateToDiscover,
            onNavigateToMovie = onNavigateToMovie,
            onNavigateToEpisode = onNavigateToEpisode,
            onNavigateToAllUpNext = onNavigateToAllUpNext,
            onNavigateToAllWatchlist = onNavigateToAllWatchlist,
            onNavigateToAllPersonal = onNavigateToAllPersonal,
            onNavigateToTodayOverview = onNavigateToTodayOverview,
            onNavigateToAllRecommended = onNavigateToAllRecommended,
            onNavigateToPerson = onNavigateToPerson,
            onNavigateToVip = onNavigateToVip,
            onNavigateToCalendar = onNavigateToCalendar,
            onNavigateToToday = onNavigateToToday,
            onNavigateToList = onNavigateToList,
        )
    }
}

internal fun NavController.navigateToHome() {
    navigate(route = HomeDestination) {
        popUpToTop(this@navigateToHome)
    }
}
