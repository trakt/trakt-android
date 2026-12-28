package tv.trakt.trakt.core.profile.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.people.follow.model.FollowedPeopleSurface
import tv.trakt.trakt.core.profile.ProfileScreen

@Serializable
internal data object ProfileDestination

internal fun NavGraphBuilder.profileScreen(
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToEpisode: (showId: TraktId, episode: Episode) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToProgress: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToUser: (User) -> Unit,
    onNavigateToSocial: () -> Unit,
    onNavigateToPerson: (Person) -> Unit,
    onNavigateToCastCrew: () -> Unit,
    onNavigateToLeaderboard: (followingCount: Int?) -> Unit,
    onNavigateToVip: (VipUpsellSource) -> Unit,
) {
    composable<ProfileDestination> {
        ProfileScreen(
            viewModel = koinViewModel(),
            peopleViewModel = koinViewModel(
                parameters = { parametersOf(FollowedPeopleSurface.Profile) },
            ),
            onNavigateToShow = onNavigateToShow,
            onNavigateToMovie = onNavigateToMovie,
            onNavigateToEpisode = onNavigateToEpisode,
            onNavigateToFavorites = onNavigateToFavorites,
            onNavigateToProgress = onNavigateToProgress,
            onNavigateToActivity = onNavigateToActivity,
            onNavigateToLibrary = onNavigateToLibrary,
            onNavigateToHistory = onNavigateToHistory,
            onNavigateToDiscover = onNavigateToDiscover,
            onNavigateToSettings = onNavigateToSettings,
            onNavigateToUser = onNavigateToUser,
            onNavigateToSocial = onNavigateToSocial,
            onNavigateToPerson = onNavigateToPerson,
            onNavigateToCastCrew = onNavigateToCastCrew,
            onNavigateToLeaderboard = onNavigateToLeaderboard,
            onNavigateToVip = onNavigateToVip,
        )
    }
}

internal fun NavController.navigateToProfile() {
    navigate(route = ProfileDestination)
}
