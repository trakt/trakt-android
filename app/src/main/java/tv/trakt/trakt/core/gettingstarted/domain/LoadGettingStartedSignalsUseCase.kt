package tv.trakt.trakt.core.gettingstarted.domain

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.core.user.usecases.social.LoadUserSocialUseCase

internal class LoadGettingStartedSignalsUseCase(
    private val loadWatchlistUseCase: LoadUserWatchlistUseCase,
    private val loadProgressUseCase: LoadUserProgressUseCase,
    private val loadRatingsUseCase: LoadUserRatingsUseCase,
    private val loadSocialUseCase: LoadUserSocialUseCase,
) {
    suspend fun loadSignals(): GettingStartedSignals =
        coroutineScope {
            val watchlist = async { loadWatchlistUseCase.loadWatchlist() }
            val moviePlays = async {
                loadProgressUseCase.loadMoviesProgress(notifyUpdate = false).sumOf { it.plays.size }
            }
            val episodePlays = async {
                loadProgressUseCase.loadShowsProgress(notifyUpdate = false).sumOf { show ->
                    show.seasons.sumOf { season -> season.episodes.sumOf { it.plays.size } }
                }
            }
            val ratings = listOf(
                async { loadRatingsUseCase.loadMovies().size },
                async { loadRatingsUseCase.loadShows().size },
                async { loadRatingsUseCase.loadSeasons().size },
                async { loadRatingsUseCase.loadEpisodes().size },
            )
            val following = async { loadSocialUseCase.loadFollowingIds() }

            val (shows, movies) = watchlist.await()
            GettingStartedSignals(
                watchlist = shows.size + movies.size,
                plays = moviePlays.await() + episodePlays.await(),
                ratings = ratings.sumOf { it.await() },
                following = following.await().size,
            )
        }
}
