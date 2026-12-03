package tv.trakt.trakt.core.summary.shows.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExtraVideo
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.comments.model.CommentsFilter
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.sentiment.model.MediaInsights
import tv.trakt.trakt.core.summary.shows.ShowDetailsScreen

@Serializable
internal data class ShowDetailsDestination(
    val showId: Int,
)

internal fun NavGraphBuilder.showDetailsScreen(
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToComments: (Show, CommentsFilter) -> Unit,
    onNavigateToList: (Show, CustomList) -> Unit,
    onNavigateToPerson: (Show, Person, PersonCreditsRole) -> Unit,
    onNavigateToEpisode: (showId: TraktId, episode: Episode) -> Unit,
    onNavigateToTrivia: (Show) -> Unit,
    onNavigateToLore: (Show) -> Unit,
    onNavigateToRecap: (Show) -> Unit,
    onNavigateToAwards: (Show) -> Unit,
    onNavigateToPersonLink: (Show, SlugId) -> Unit,
    onNavigateToSentiment: (Show, MediaInsights) -> Unit,
    onNavigateToTrailer: (String) -> Unit,
    onNavigateToExtra: (ExtraVideo) -> Unit,
    onNavigateToAllSeasons: (Show, Int?) -> Unit,
    onNavigateToHistory: (Show, Int) -> Unit,
    onNavigateToAllStreamings: (Show) -> Unit,
    onNavigateToAllCredits: (Show) -> Unit,
    onNavigateToAllSoundtrack: (Show, currentSeason: Int?) -> Unit,
    onNavigateToUser: (User) -> Unit,
    onNavigateToWatchlist: () -> Unit,
    onNavigateVip: (VipUpsellSource) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToCustomList: (CustomList) -> Unit,
) {
    composable<ShowDetailsDestination> { entry ->
        val showId = entry.toRoute<ShowDetailsDestination>().showId.toTraktId()

        ShowDetailsScreen(
            viewModel = koinViewModel(),
            notesViewModel = koinViewModel(
                parameters = { parametersOf(MediaType.Show, showId) },
            ),
            loreViewModel = koinViewModel(
                parameters = { parametersOf(MediaType.Show, showId) },
            ),
            recapViewModel = koinViewModel(
                parameters = { parametersOf(showId) },
            ),
            awardsViewModel = koinViewModel(
                parameters = { parametersOf(MediaType.Show, showId) },
            ),
            onShowClick = { onNavigateToShow(it.ids.trakt) },
            onEpisodeClick = { showId, episode -> onNavigateToEpisode(showId, episode) },
            onCommentsClick = { show, filter ->
                onNavigateToComments(show, filter)
            },
            onListClick = { show, list -> onNavigateToList(show, list) },
            onPersonClick = { show, person, role -> onNavigateToPerson(show, person, role) },
            onTriviaClick = { show -> onNavigateToTrivia(show) },
            onLoreClick = { show -> onNavigateToLore(show) },
            onRecapClick = { show -> onNavigateToRecap(show) },
            onAwardsClick = { show -> onNavigateToAwards(show) },
            onPersonLinkClick = { show, slug -> onNavigateToPersonLink(show, slug) },
            onSentimentClick = { show, insights -> onNavigateToSentiment(show, insights) },
            onTrailerClick = { url -> onNavigateToTrailer(url) },
            onExtraClick = { extra -> onNavigateToExtra(extra) },
            onAllSeasonsClick = onNavigateToAllSeasons,
            onNavigateToHistory = onNavigateToHistory,
            onNavigateToAllStreamings = onNavigateToAllStreamings,
            onNavigateToAllCredits = onNavigateToAllCredits,
            onNavigateToAllSoundtrack = onNavigateToAllSoundtrack,
            onNavigateToUser = onNavigateToUser,
            onNavigateToWatchlist = onNavigateToWatchlist,
            onNavigateVip = onNavigateVip,
            onNavigateBack = onNavigateBack,
            onNavigateToList = onNavigateToCustomList,
        )
    }
}

internal fun NavController.navigateToShow(showId: TraktId) {
    navigate(route = ShowDetailsDestination(showId.value))
}
