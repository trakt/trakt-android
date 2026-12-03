package tv.trakt.trakt.core.summary.recap.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.summary.recap.RecapScreen

@Serializable
internal data class RecapDestination(
    val showId: Int,
    val showTitle: String,
    val showImage: String?,
)

internal fun NavGraphBuilder.recapScreen(
    onNavigateToPerson: (SlugId, RecapDestination) -> Unit,
    onNavigateVip: (VipUpsellSource) -> Unit,
    onNavigateBack: () -> Unit,
) {
    composable<RecapDestination> { entry ->
        val dest = entry.toRoute<RecapDestination>()
        RecapScreen(
            viewModel = koinViewModel(
                parameters = { parametersOf(TraktId(dest.showId)) },
            ),
            showTitle = dest.showTitle,
            showImage = dest.showImage,
            onNavigateToPerson = { slug -> onNavigateToPerson(slug, dest) },
            onNavigateVip = onNavigateVip,
            onNavigateBack = onNavigateBack,
        )
    }
}

internal fun NavController.navigateToRecap(
    showId: TraktId,
    showTitle: String,
    showImage: String?,
) {
    navigate(
        route = RecapDestination(
            showId = showId.value,
            showTitle = showTitle,
            showImage = showImage,
        ),
    )
}
