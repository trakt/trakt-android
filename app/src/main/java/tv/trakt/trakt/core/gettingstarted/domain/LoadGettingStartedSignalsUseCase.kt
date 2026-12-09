package tv.trakt.trakt.core.gettingstarted.domain

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.data.remote.UserRemoteSource
import tv.trakt.trakt.core.user.usecases.social.LoadUserSocialUseCase

internal class LoadGettingStartedSignalsUseCase(
    private val userRemoteSource: UserRemoteSource,
    private val loadWatchlistUseCase: LoadUserWatchlistUseCase,
    private val loadSocialUseCase: LoadUserSocialUseCase,
) {
    suspend fun loadSignals(): GettingStartedSignals =
        coroutineScope {
            val stats = async { userRemoteSource.getStats(userId = "me") }
            val watchlist = async { loadWatchlistUseCase.loadWatchlist() }
            val following = async { loadSocialUseCase.loadFollowingIds() }

            val (shows, movies) = watchlist.await()
            val userStats = stats.await()
            GettingStartedSignals(
                watchlist = shows.size + movies.size,
                plays = userStats?.let { it.totalPlays ?: (it.movies.plays + it.episodes.plays) } ?: 0,
                ratings = userStats?.ratings?.total ?: 0,
                following = following.await().size,
            )
        }
}
