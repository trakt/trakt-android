package tv.trakt.trakt.core.lists.sections.watchlist.features.context.movies

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.model.User

@Immutable
internal data class WatchlistMovieContextState(
    val loadingWatched: LoadingState = Idle,
    val loadingWatchlist: LoadingState = Idle,
    val loadingCheckIn: LoadingState = Idle,
    val user: User? = null,
    val error: Exception? = null,
) {
    val isLoading: Boolean
        get() = loadingWatched.isLoading ||
            loadingWatchlist.isLoading ||
            loadingCheckIn.isLoading
}
