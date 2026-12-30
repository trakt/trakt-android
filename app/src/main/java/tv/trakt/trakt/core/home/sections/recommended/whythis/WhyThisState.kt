package tv.trakt.trakt.core.home.sections.recommended.whythis

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.recommended.RecommendedPerson
import tv.trakt.trakt.common.model.recommended.RecommendedSource

@Immutable
internal data class WhyThisState(
    val sources: ImmutableList<RecommendedSource> = persistentListOf(),
    val people: ImmutableList<RecommendedPerson> = persistentListOf(),
    val loading: LoadingState = LoadingState.Idle,
    val user: User? = null,
    val followEnabled: Boolean = false,
    val followedIds: ImmutableSet<TraktId> = persistentSetOf(),
    val followPendingIds: ImmutableSet<TraktId> = persistentSetOf(),
) {
    val isFreeUser: Boolean
        get() = user != null && !user.isAnyVip
}
