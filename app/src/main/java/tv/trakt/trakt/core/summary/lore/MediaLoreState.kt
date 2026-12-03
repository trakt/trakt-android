package tv.trakt.trakt.core.summary.lore

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.summary.lore.model.LoreMenuMedia
import tv.trakt.trakt.core.summary.lore.model.LoreProgress
import tv.trakt.trakt.core.summary.lore.model.LoreTab
import tv.trakt.trakt.core.summary.lore.model.LoreWatched

@Immutable
internal data class MediaLoreState(
    val mediaType: MediaType = MediaType.Movie,
    val enabled: Boolean = false,
    val lore: MediaLore? = null,
    val user: User? = null,
    val watched: LoreWatched? = null,
    val firstSeasonWatched: Boolean? = null,
    val tab: LoreTab = LoreTab.Setup,
    val loading: LoadingState = LoadingState.Idle,
    val menu: LoreMenuMedia? = null,
    val collection: UserCollectionState = UserCollectionState.Default,
) {
    val visible: Boolean
        get() {
            if (!enabled || lore == null) return false
            if (mediaType != MediaType.Show || !isSignedIn) return true
            return firstSeasonWatched == false
        }

    val upsellSource: VipUpsellSource
        get() = when (mediaType) {
            MediaType.Show -> VipUpsellSource.ShowLore
            MediaType.Movie, MediaType.Season, MediaType.Episode -> VipUpsellSource.MovieLore
        }

    val isVip: Boolean
        get() = user?.isAnyVip == true

    val isSignedIn: Boolean
        get() = user != null

    /**
     * Signed-in users wait for their history before seen states show; signed-out users see none.
     */
    val isHistoryLoading: Boolean
        get() = isSignedIn && watched == null

    val progress: LoreProgress?
        get() = lore?.let {
            LoreProgress.from(
                lore = it,
                watched = watched ?: LoreWatched.None,
            )
        }
}
