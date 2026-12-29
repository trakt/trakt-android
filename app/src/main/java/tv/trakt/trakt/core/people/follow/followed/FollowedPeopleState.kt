package tv.trakt.trakt.core.people.follow.followed

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.FollowedPersonTitle
import tv.trakt.trakt.core.people.follow.model.FollowedPersonItem

@Immutable
internal data class FollowedPeopleState(
    val enabled: Boolean = false,
    val people: ImmutableList<FollowedPersonItem> = persistentListOf(),
    val titles: ImmutableList<FollowedPersonTitle> = persistentListOf(),
    val followedIds: ImmutableSet<TraktId> = persistentSetOf(),
    val followPendingIds: ImmutableSet<TraktId> = persistentSetOf(),
    val followedAnyoneBefore: Boolean = false,
    val collapsed: Boolean = false,
    val loading: LoadingState = LoadingState.Idle,
    val error: Exception? = null,
) {
    val isFollowingNobody: Boolean
        get() = loading.isDone && error == null && people.isEmpty()

    val isExpectingSuggestions: Boolean
        get() = !loading.isDone && people.isEmpty() && !followedAnyoneBefore
}
