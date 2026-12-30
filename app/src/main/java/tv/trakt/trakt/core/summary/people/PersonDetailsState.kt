package tv.trakt.trakt.core.summary.people

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.core.summary.people.model.PersonCreditItem
import java.time.ZoneOffset.UTC

@Immutable
internal data class PersonDetailsState(
    val user: User? = null,
    val personDetails: Person? = null,
    val personBackdropUrl: String? = null,
    val preferredCreditsFilter: String? = null,
    val personShowCredits: ImmutableMap<String, ImmutableList<PersonCreditItem.ShowItem>>? = null,
    val personMovieCredits: ImmutableMap<String, ImmutableList<PersonCreditItem.MovieItem>>? = null,
    val collection: UserCollectionState = UserCollectionState.Default,
    val filter: GlobalFilter = GlobalFilter.Default,
    val loadingDetails: LoadingState = LoadingState.Idle,
    val loadingShowCredits: LoadingState = LoadingState.Idle,
    val loadingMovieCredits: LoadingState = LoadingState.Idle,
    val navigateShow: TraktId? = null,
    val navigateMovie: TraktId? = null,
    val error: Exception? = null,
    val showCreditsError: Exception? = null,
    val movieCreditsError: Exception? = null,
    val spoilersHidden: Boolean = true,
    val followEnabled: Boolean = false,
    val loadingFollowed: LoadingState = LoadingState.Idle,
    val followedIds: ImmutableSet<TraktId> = persistentSetOf(),
    val followPendingIds: ImmutableSet<TraktId> = persistentSetOf(),
) {
    val loadingCredits: LoadingState
        get() = when {
            loadingShowCredits.isDone && loadingMovieCredits.isDone -> LoadingState.Done
            loadingShowCredits.isIdle && loadingMovieCredits.isIdle -> LoadingState.Idle
            else -> LoadingState.Loading
        }

    val isFollowed: Boolean
        get() = personDetails?.ids?.trakt in followedIds

    val isFollowLoading: Boolean
        get() = personDetails?.ids?.trakt in followPendingIds

    val isFollowSkeletonVisible: Boolean
        get() = when (personDetails?.followable) {
            true -> !loadingFollowed.isDone
            null -> loadingDetails.isLoading
            false -> false
        }

    val careerStart: Int?
        get() = listOfNotNull(personShowCredits, personMovieCredits)
            .flatMap { it.values.flatten() }
            .mapNotNull { it.released?.atZone(UTC)?.year }
            .filter { it > 0 }
            .minOrNull()
}
