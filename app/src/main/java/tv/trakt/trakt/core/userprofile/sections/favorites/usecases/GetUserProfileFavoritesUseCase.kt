package tv.trakt.trakt.core.userprofile.sections.favorites.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import tv.trakt.trakt.common.core.favorites.FavoriteItem
import tv.trakt.trakt.common.core.favorites.getFavoriteSorting
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.data.remote.UserFavoritesRemoteSource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.sorting.SortType
import tv.trakt.trakt.common.model.sorting.Sorting
import tv.trakt.trakt.core.profile.sections.favorites.usecases.GetForYouFavoritesUseCase

internal class GetUserProfileFavoritesUseCase(
    private val remoteSource: UserFavoritesRemoteSource,
    private val getForYouFavoritesUseCase: GetForYouFavoritesUseCase,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    suspend fun getUserFavorites(
        userId: TraktId,
        mode: MediaMode? = null,
        sorting: Sorting? = null,
    ): ImmutableList<FavoriteItem> {
        if (sorting?.type == SortType.ForYou) {
            return getForYouFavorites(userId, mode ?: MediaMode.Media)
        }

        return coroutineScope {
            val showsAsync = if (mode == null || mode.isMediaOrShows) {
                async {
                    remoteSource.getFavoriteShows(
                        userId = userId.value.toString(),
                        sorting = sorting,
                        extended = "full,colors",
                    )
                }
            } else {
                null
            }

            val moviesAsync = if (mode == null || mode.isMediaOrMovies) {
                async {
                    remoteSource.getFavoriteMovies(
                        userId = userId.value.toString(),
                        sorting = sorting,
                        extended = "full,colors",
                    )
                }
            } else {
                null
            }

            val (showsRatings, moviesRatings) = loadUserRatingsUseCase.loadAllIfNeeded()

            val shows = showsAsync?.await()?.asyncMap {
                val show = Show.fromDto(it.show)
                FavoriteItem.ShowItem(
                    show = show,
                    rank = it.rank,
                    listedAt = it.listedAt.toInstant(),
                    userRating = showsRatings[show.ids.trakt],
                )
            } ?: emptyList()

            val movies = moviesAsync?.await()?.asyncMap {
                val movie = Movie.fromDto(it.movie)
                FavoriteItem.MovieItem(
                    movie = movie,
                    rank = it.rank,
                    listedAt = it.listedAt.toInstant(),
                    userRating = moviesRatings[movie.ids.trakt],
                )
            } ?: emptyList()

            val localizedShows = getLocalizedTitlesUseCase.localizeShows(
                items = shows,
                show = { it.show },
                update = { item, show -> item.copy(show = show) },
            )
            val localizedMovies = getLocalizedTitlesUseCase.localizeMovies(
                items = movies,
                movie = { it.movie },
                update = { item, movie -> item.copy(movie = movie) },
            )

            (localizedShows + localizedMovies)
                .sortedWith(getFavoriteSorting(sorting))
                .toImmutableList()
        }
    }

    private suspend fun getForYouFavorites(
        userId: TraktId,
        mode: MediaMode,
    ): ImmutableList<FavoriteItem> {
        val (showsRatings, moviesRatings) = loadUserRatingsUseCase.loadAllIfNeeded()

        return getForYouFavoritesUseCase.getFavorites(
            mode = mode,
            userId = userId.value.toString(),
        ).map {
            when (it) {
                is FavoriteItem.ShowItem -> it.copy(userRating = showsRatings[it.id])
                is FavoriteItem.MovieItem -> it.copy(userRating = moviesRatings[it.id])
            }
        }.toImmutableList()
    }
}
