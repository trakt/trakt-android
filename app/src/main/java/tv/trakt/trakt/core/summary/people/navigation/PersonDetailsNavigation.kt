package tv.trakt.trakt.core.summary.people.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import timber.log.Timber
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.summary.awards.model.AwardsTarget
import tv.trakt.trakt.core.summary.people.PersonDetailsScreen
import tv.trakt.trakt.core.summary.people.all.AllPersonCreditsDestination
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole

@Serializable
internal data class PersonDestination(
    val personId: Int?,
    val personSlug: String? = null,
    val sourceMediaId: Int?,
    val backdropUrl: String?,
    val creditsFilter: String? = null,
)

internal fun NavGraphBuilder.personDetailsScreen(
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToAllCredits: (AllPersonCreditsDestination) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToList: (CustomList) -> Unit,
) {
    composable<PersonDestination> { entry ->
        val route = entry.toRoute<PersonDestination>()
        PersonDetailsScreen(
            viewModel = koinViewModel(),
            awardsViewModel = koinViewModel(
                parameters = { parametersOf(AwardsTarget.Person(route.personSlug ?: route.personId.toString())) },
            ),
            onNavigateBack = onNavigateBack,
            onNavigateToShow = onNavigateToShow,
            onNavigateToMovie = onNavigateToMovie,
            onNavigateToAllCredits = onNavigateToAllCredits,
            onNavigateToList = onNavigateToList,
        )
    }
}

internal fun NavController.navigateToPerson(
    personId: TraktId,
    sourceMediaId: TraktId?,
    backdropUrl: String?,
    creditsRole: PersonCreditsRole? = null,
) {
    if (personId.value <= 0) {
        Timber.d("Invalid personId: %s", personId.value)
        return
    }

    navigate(
        route = PersonDestination(
            personId = personId.value,
            sourceMediaId = sourceMediaId?.value,
            backdropUrl = backdropUrl,
            creditsFilter = creditsRole?.filterKey,
        ),
    )
}

internal fun NavController.navigateToPerson(
    personSlug: SlugId,
    sourceMediaId: TraktId?,
    backdropUrl: String?,
) {
    if (personSlug.value.isBlank()) {
        Timber.d("Invalid personSlug")
        return
    }

    navigate(
        route = PersonDestination(
            personId = null,
            personSlug = personSlug.value,
            sourceMediaId = sourceMediaId?.value,
            backdropUrl = backdropUrl,
        ),
    )
}
