package tv.trakt.trakt.core.summary.recap

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.common.model.recap.ShowRecapStory
import tv.trakt.trakt.core.summary.recap.model.CaughtUp
import tv.trakt.trakt.core.summary.recap.model.RecapTab

@Immutable
internal data class SeasonRecapState(
    val enabled: Boolean = false,
    val user: User? = null,
    val caughtUp: CaughtUp? = null,
    val recap: SeasonRecap? = null,
    val story: ShowRecapStory? = null,
    val tab: RecapTab = RecapTab.Recap,
    val loading: LoadingState = LoadingState.Idle,
) {
    val visible: Boolean
        get() = enabled && user != null && caughtUp != null && recap != null

    val isVip: Boolean
        get() = user?.isAnyVip == true

    val hasTabs: Boolean
        get() = !isVip || story != null
}
