package tv.trakt.trakt.core.summary.episodes.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.summary.episodes.EpisodeDetailsScreen
import tv.trakt.trakt.core.summary.episodes.EpisodeDetailsViewModel
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole

@Serializable
internal data class EpisodeDetailsDestination(
    val showId: Int,
    val episodeId: Int,
    val season: Int,
    val episode: Int,
)

internal fun SavedStateHandle.setEpisodeDetails(episode: Episode) {
    this[EpisodeDetailsDestination::episodeId.name] = episode.ids.trakt.value
    this[EpisodeDetailsDestination::season.name] = episode.season
    this[EpisodeDetailsDestination::episode.name] = episode.number
}

internal fun NavGraphBuilder.episodeDetailsScreen(
    onShowClick: ((Show) -> Unit),
    onPersonClick: ((Show, Episode, Person, PersonCreditsRole?) -> Unit),
    onNavigateToHistory: (Show, Episode, Int) -> Unit,
    onNavigateToAllStreamings: (Show, Episode) -> Unit,
    onNavigateToUser: (User) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToList: (CustomList) -> Unit,
) {
    composable<EpisodeDetailsDestination> { entry ->
        val viewModel: EpisodeDetailsViewModel = koinViewModel()
        val episode by remember(viewModel) {
            viewModel.state.map { it.episode }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(null)

        LaunchedEffect(episode?.ids?.trakt) {
            episode?.let { entry.savedStateHandle.setEpisodeDetails(it) }
        }

        EpisodeDetailsScreen(
            viewModel = viewModel,
            onShowClick = onShowClick,
            onPersonClick = onPersonClick,
            onNavigateToHistory = onNavigateToHistory,
            onNavigateToAllStreamings = onNavigateToAllStreamings,
            onNavigateToUser = onNavigateToUser,
            onNavigateBack = onNavigateBack,
            onNavigateToList = onNavigateToList,
        )
    }
}

internal fun NavController.navigateToEpisode(
    showId: TraktId,
    episode: Episode,
) {
    navigateToEpisode(
        showId = showId,
        episodeId = episode.ids.trakt,
        episodeSeason = episode.season,
        episodeNumber = episode.number,
    )
}

internal fun NavController.navigateToEpisode(
    showId: TraktId,
    episodeId: TraktId,
    episodeSeason: Int,
    episodeNumber: Int,
) {
    val entry = currentBackStackEntry
    val currentShowId = entry?.arguments?.getInt("showId")
    val currentEpisodeId = entry?.savedStateHandle?.get<Int>(EpisodeDetailsDestination::episodeId.name)
    if (currentShowId == showId.value && currentEpisodeId == episodeId.value) {
        // Already on the episode details screen.
        return
    }

    navigate(
        route = EpisodeDetailsDestination(
            showId = showId.value,
            episodeId = episodeId.value,
            season = episodeSeason,
            episode = episodeNumber,
        ),
    )
}
