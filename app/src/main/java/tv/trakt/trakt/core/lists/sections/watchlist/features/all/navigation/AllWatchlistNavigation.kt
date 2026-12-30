package tv.trakt.trakt.core.lists.sections.watchlist.features.all.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.lists.SmartListFilters
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.lists.sections.watchlist.features.all.AllWatchlistScreen

@Serializable
internal data object ListsWatchlistDestination

internal fun NavGraphBuilder.allWatchlistScreen(
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToReorder: () -> Unit,
    onNavigateToVip: (VipUpsellSource) -> Unit,
    onNavigateToCreateSmartList: (SmartListFilters) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateToUser: (User) -> Unit,
) {
    composable<ListsWatchlistDestination> {
        AllWatchlistScreen(
            viewModel = koinViewModel(),
            onShowClick = onNavigateToShow,
            onMovieClick = onNavigateToMovie,
            onReorderClick = onNavigateToReorder,
            onVipClick = onNavigateToVip,
            onCreateSmartListClick = onNavigateToCreateSmartList,
            onNavigateBack = onNavigateBack,
            onListClick = onNavigateToList,
            onUserClick = onNavigateToUser,
        )
    }
}

internal fun NavController.navigateToWatchlist() {
    navigate(route = ListsWatchlistDestination)
}
