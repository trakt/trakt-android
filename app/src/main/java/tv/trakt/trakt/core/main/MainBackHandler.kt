package tv.trakt.trakt.core.main

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import tv.trakt.trakt.core.home.navigation.HomeDestination
import tv.trakt.trakt.core.main.navigation.isMainDestination
import tv.trakt.trakt.core.main.navigation.isStartDestination
import tv.trakt.trakt.core.main.navigation.navigateToMainDestination

@Composable
internal fun MainBackHandler(
    navController: NavHostController,
    currentDestination: NavDestination?,
    navigationEnabled: Boolean,
    appLinkLoading: Boolean,
    yearInReviewVisible: Boolean,
    onCancelAppLink: () -> Unit,
    onDismissYearInReview: () -> Unit,
) {
    val localActivity = LocalActivity.current

    BackHandler(enabled = navigationEnabled) {
        when {
            isStartDestination(currentDestination) -> localActivity?.finish()
            isMainDestination(currentDestination) -> navController.navigateToMainDestination(HomeDestination)
            else -> navController.popBackStack()
        }
    }

    BackHandler(
        enabled = appLinkLoading,
        onBack = onCancelAppLink,
    )

    BackHandler(
        enabled = yearInReviewVisible,
        onBack = onDismissYearInReview,
    )
}
