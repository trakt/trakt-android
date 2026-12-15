package tv.trakt.trakt.core.discover.sections.all.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.lists.SmartListFilters
import tv.trakt.trakt.core.discover.sections.all.AllDiscoverScreen

@Serializable
internal data class DiscoverDestination(
    val source: DiscoverSection,
)

internal fun NavGraphBuilder.discoverAllScreen(
    onNavigateBack: () -> Unit,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToCreateSmartList: (SmartListFilters) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateToVip: () -> Unit,
) {
    composable<DiscoverDestination> {
        AllDiscoverScreen(
            viewModel = koinViewModel(),
            onNavigateToShow = onNavigateToShow,
            onNavigateToMovie = onNavigateToMovie,
            onNavigateToCreateSmartList = onNavigateToCreateSmartList,
            onNavigateToVip = onNavigateToVip,
            onNavigateBack = onNavigateBack,
            onNavigateToList = onNavigateToList,
        )
    }
}

internal fun NavController.navigateToDiscoverAll(source: DiscoverSection) {
    navigate(
        route = DiscoverDestination(
            source = source,
        ),
    )
}
