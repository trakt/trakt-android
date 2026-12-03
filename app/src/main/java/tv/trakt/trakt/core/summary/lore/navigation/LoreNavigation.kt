package tv.trakt.trakt.core.summary.lore.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.summary.lore.LoreScreen

@Serializable
internal data class LoreDestination(
    val mediaId: Int,
    val mediaType: MediaType,
    val mediaTitle: String,
    val mediaImage: String?,
)

private fun LoreDestination.posterUrl(): String? {
    val id = TraktId(mediaId)
    val images = when (mediaType) {
        MediaType.Show -> Images.forShow(id)
        MediaType.Movie, MediaType.Season, MediaType.Episode -> Images.forMovie(id)
    }
    return images.getPosterUrl()
}

internal fun NavGraphBuilder.loreScreen(
    onNavigateToPerson: (SlugId, LoreDestination) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateVip: (VipUpsellSource) -> Unit,
    onNavigateBack: () -> Unit,
) {
    composable<LoreDestination> { entry ->
        val dest = entry.toRoute<LoreDestination>()
        LoreScreen(
            viewModel = koinViewModel(
                parameters = {
                    parametersOf(
                        dest.mediaType,
                        TraktId(dest.mediaId),
                    )
                },
            ),
            mediaTitle = dest.mediaTitle,
            mediaImage = dest.mediaImage,
            mediaPoster = dest.posterUrl(),
            onNavigateToPerson = { slug -> onNavigateToPerson(slug, dest) },
            onNavigateToMovie = onNavigateToMovie,
            onNavigateToShow = onNavigateToShow,
            onNavigateToList = onNavigateToList,
            onNavigateVip = onNavigateVip,
            onNavigateBack = onNavigateBack,
        )
    }
}

internal fun NavController.navigateToLore(
    mediaId: TraktId,
    mediaType: MediaType,
    mediaTitle: String,
    mediaImage: String?,
) {
    navigate(
        route = LoreDestination(
            mediaId = mediaId.value,
            mediaType = mediaType,
            mediaTitle = mediaTitle,
            mediaImage = mediaImage,
        ),
    )
}
