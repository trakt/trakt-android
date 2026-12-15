package tv.trakt.trakt.core.main.ui.watchlistprompt

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import tv.trakt.trakt.common.model.Images.Size
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.reactions.MediaReactionsTarget
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.model.toShareTarget

internal const val WATCHLIST_PROMPT_SOURCE = "watchlist-prompt"

@Stable
internal class WatchlistPrompt(
    val reactionsTarget: MediaReactionsTarget,
    val shareTarget: ShareTarget,
    val posterUrl: String?,
    val onChangeList: () -> Unit,
) {
    private val dismissed = CompletableDeferred<Unit>()

    fun dismiss() {
        dismissed.complete(Unit)
    }

    suspend fun awaitDismiss() {
        dismissed.await()
    }
}

@Stable
internal class WatchlistPromptHostState {
    var currentPrompt: WatchlistPrompt? by mutableStateOf(null)
        private set

    suspend fun show(
        movie: Movie,
        onChangeList: () -> Unit,
    ) {
        show(
            prompt = WatchlistPrompt(
                reactionsTarget = MediaReactionsTarget(MediaType.Movie, movie.ids.trakt),
                shareTarget = movie.toShareTarget(WATCHLIST_PROMPT_SOURCE),
                posterUrl = movie.images?.getPosterUrl(Size.Thumb),
                onChangeList = onChangeList,
            ),
        )
    }

    suspend fun show(
        show: Show,
        onChangeList: () -> Unit,
    ) {
        show(
            prompt = WatchlistPrompt(
                reactionsTarget = MediaReactionsTarget(MediaType.Show, show.ids.trakt),
                shareTarget = show.toShareTarget(WATCHLIST_PROMPT_SOURCE),
                posterUrl = show.images?.getPosterUrl(Size.Thumb),
                onChangeList = onChangeList,
            ),
        )
    }

    private suspend fun show(prompt: WatchlistPrompt) {
        currentPrompt?.dismiss()
        currentPrompt = prompt

        try {
            prompt.awaitDismiss()
        } finally {
            if (currentPrompt === prompt) {
                currentPrompt = null
            }
        }
    }
}
