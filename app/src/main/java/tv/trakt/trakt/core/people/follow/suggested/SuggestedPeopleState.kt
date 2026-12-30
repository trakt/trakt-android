package tv.trakt.trakt.core.people.follow.suggested

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.SuggestedPeople
import tv.trakt.trakt.common.model.people.SuggestedPeople.Source.Popular

@Immutable
internal data class SuggestedPeopleState(
    val enabled: Boolean = false,
    val suggested: SuggestedPeople? = null,
    val followedIds: ImmutableSet<TraktId> = persistentSetOf(),
    val followPendingIds: ImmutableSet<TraktId> = persistentSetOf(),
    val hiddenIds: ImmutableSet<TraktId> = persistentSetOf(),
    val collapsed: Boolean = false,
    val loading: LoadingState = LoadingState.Idle,
    val error: Exception? = null,
) {
    val isPopular: Boolean
        get() = suggested?.source == Popular
}
