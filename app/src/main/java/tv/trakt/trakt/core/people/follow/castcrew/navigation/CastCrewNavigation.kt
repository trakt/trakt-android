package tv.trakt.trakt.core.people.follow.castcrew.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.core.people.follow.castcrew.CastCrewScreen
import tv.trakt.trakt.core.people.follow.model.FollowedPeopleSurface
import tv.trakt.trakt.core.people.follow.model.SuggestedPeopleSource

@Serializable
internal data object CastCrewDestination

internal fun NavGraphBuilder.castCrewScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPerson: (Person) -> Unit,
) {
    composable<CastCrewDestination> {
        CastCrewScreen(
            viewModel = koinViewModel(
                parameters = { parametersOf(FollowedPeopleSurface.Manage) },
            ),
            suggestedViewModel = koinViewModel(
                parameters = { parametersOf(SuggestedPeopleSource.CastCrew) },
            ),
            onNavigateBack = onNavigateBack,
            onNavigateToPerson = onNavigateToPerson,
        )
    }
}

internal fun NavController.navigateToCastCrew() {
    navigate(route = CastCrewDestination) {
        launchSingleTop = true
    }
}
