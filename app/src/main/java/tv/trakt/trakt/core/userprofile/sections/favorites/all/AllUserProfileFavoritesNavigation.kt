package tv.trakt.trakt.core.userprofile.sections.favorites.all

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.billing.model.VipUpsellSource

@Serializable
internal data class AllUserProfileFavoritesDestination(
    val userId: Int,
)

internal fun NavGraphBuilder.allUserProfileFavoritesScreen(
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToVip: (VipUpsellSource) -> Unit,
    onNavigateBack: () -> Unit,
) {
    composable<AllUserProfileFavoritesDestination> {
        AllUserProfileFavoritesScreen(
            onNavigateToShow = onNavigateToShow,
            onNavigateToMovie = onNavigateToMovie,
            onVipClick = onNavigateToVip,
            onNavigateBack = onNavigateBack,
        )
    }
}

internal fun NavController.navigateToAllUserProfileFavorites(userId: TraktId) {
    navigate(route = AllUserProfileFavoritesDestination(userId = userId.value))
}
