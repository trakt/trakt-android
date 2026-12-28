package tv.trakt.trakt.core.lists.sections.personal.features.all.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.lists.SmartList
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.lists.sections.personal.features.all.AllPersonalListScreen

@Serializable
internal data class ListsPersonalDestination(
    val listId: Int,
    val listTitle: String,
    val listDescription: String?,
    val listPrivacy: CustomList.Privacy?,
)

internal fun NavGraphBuilder.allPersonalListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToEpisode: (TraktId, Episode) -> Unit,
    onNavigateToReorder: (CustomList) -> Unit,
    onNavigateToPerson: (Person) -> Unit,
    onNavigateToAddFromLists: (CustomList) -> Unit,
    onNavigateToConvertSmartList: (CustomList) -> Unit,
    onNavigateToCreateSmartList: () -> Unit,
    onNavigateToSmartListRedirect: (SmartList) -> Unit,
    onNavigateToVip: (VipUpsellSource) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
) {
    composable<ListsPersonalDestination> {
        AllPersonalListScreen(
            viewModel = koinViewModel(),
            onNavigateBack = onNavigateBack,
            onShowClick = onNavigateToShow,
            onMovieClick = onNavigateToMovie,
            onEpisodeClick = onNavigateToEpisode,
            onReorderClick = onNavigateToReorder,
            onPersonClick = onNavigateToPerson,
            onAddFromListsClick = onNavigateToAddFromLists,
            onConvertToSmartListClick = onNavigateToConvertSmartList,
            onCreateSmartListClick = onNavigateToCreateSmartList,
            onSmartListRedirect = onNavigateToSmartListRedirect,
            onVipClick = onNavigateToVip,
            onListClick = onNavigateToList,
        )
    }
}

internal fun NavController.navigateToPersonalList(
    listId: Int,
    listTitle: String,
    listDescription: String?,
    listPrivacy: CustomList.Privacy?,
) {
    navigate(
        route = ListsPersonalDestination(
            listId = listId,
            listTitle = listTitle,
            listDescription = listDescription,
            listPrivacy = listPrivacy,
        ),
    )
}
