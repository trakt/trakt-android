package tv.trakt.trakt.core.today.overview.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.today.overview.TodayOverviewScreen
import tv.trakt.trakt.core.today.overview.model.TodayDayKind

@Serializable
internal data object TodayOverviewDestination

internal fun NavGraphBuilder.todayOverviewScreen(
    onNavigateBack: () -> Unit,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToEpisode: (showId: TraktId, episode: Episode) -> Unit,
    onNavigateToUser: (User) -> Unit,
    onNavigateToStories: (startKey: String, day: TodayDayKind) -> Unit,
) {
    composable<TodayOverviewDestination> {
        TodayOverviewScreen(
            onNavigateBack = onNavigateBack,
            onNavigateToShow = onNavigateToShow,
            onNavigateToMovie = onNavigateToMovie,
            onNavigateToEpisode = onNavigateToEpisode,
            onNavigateToUser = onNavigateToUser,
            onNavigateToStories = onNavigateToStories,
        )
    }
}

internal fun NavController.navigateToTodayOverview() {
    navigate(route = TodayOverviewDestination) {
        launchSingleTop = true
    }
}
