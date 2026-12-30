package tv.trakt.trakt.core.home.sections.recommended

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.core.home.sections.recommended.model.FollowedComingSoon
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode.ComingSoon

@Immutable
internal data class HomeRecommendedState(
    val items: ImmutableList<RecommendedItem>? = null,
    val filter: GlobalFilter? = null,
    val collapsed: Boolean? = null,
    val loading: LoadingState = LoadingState.Idle,
    val error: Exception? = null,
    val recommendedMode: RecommendedMode? = null,
    val followed: FollowedComingSoon = FollowedComingSoon(),
    val followCardPeople: ImmutableList<Person>? = null,
) {
    val isEmpty: Boolean
        get() = items?.isEmpty() == true && !(recommendedMode == ComingSoon && followed.hasFollowCard)
}

internal sealed interface HomeRecommendedEvent {
    data object HideError : HomeRecommendedEvent
}
