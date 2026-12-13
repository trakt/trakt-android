package tv.trakt.trakt.ui.snackbar

import android.content.res.Resources
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.Images.Size
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.reactions.MediaReactionsTarget
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.resources.R

internal const val WATCHLIST_PROMPT_SOURCE = "watchlist-prompt"

@Immutable
internal data class WatchlistAddedVisuals(
    val reactionsTarget: MediaReactionsTarget,
    val shareTarget: ShareTarget,
    val posterUrl: String?,
    override val message: String,
    override val actionLabel: String,
) : SnackbarVisuals {
    override val duration = SnackbarDuration.Indefinite
    override val withDismissAction = true
}

internal suspend fun SnackbarHostState.showWatchlistAdded(
    resources: Resources,
    movie: Movie,
    onChangeList: () -> Unit,
) {
    showWatchlistAdded(
        visuals = WatchlistAddedVisuals(
            reactionsTarget = MediaReactionsTarget(MediaType.Movie, movie.ids.trakt),
            shareTarget = movie.toShareTarget(WATCHLIST_PROMPT_SOURCE),
            posterUrl = movie.images?.getPosterUrl(Size.Thumb),
            message = resources.getString(R.string.action_toast_added_to_watchlist_generic),
            actionLabel = resources.getString(R.string.action_toast_action_change_list),
        ),
        onChangeList = onChangeList,
    )
}

internal suspend fun SnackbarHostState.showWatchlistAdded(
    resources: Resources,
    show: Show,
    onChangeList: () -> Unit,
) {
    showWatchlistAdded(
        visuals = WatchlistAddedVisuals(
            reactionsTarget = MediaReactionsTarget(MediaType.Show, show.ids.trakt),
            shareTarget = show.toShareTarget(WATCHLIST_PROMPT_SOURCE),
            posterUrl = show.images?.getPosterUrl(Size.Thumb),
            message = resources.getString(R.string.action_toast_added_to_watchlist_generic),
            actionLabel = resources.getString(R.string.action_toast_action_change_list),
        ),
        onChangeList = onChangeList,
    )
}

private suspend fun SnackbarHostState.showWatchlistAdded(
    visuals: WatchlistAddedVisuals,
    onChangeList: () -> Unit,
) {
    currentSnackbarData
        ?.takeIf { it.visuals is WatchlistAddedVisuals }
        ?.dismiss()

    if (showSnackbar(visuals) == SnackbarResult.ActionPerformed) {
        onChangeList()
    }
}
