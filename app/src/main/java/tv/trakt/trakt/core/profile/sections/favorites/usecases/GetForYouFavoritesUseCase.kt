package tv.trakt.trakt.core.profile.sections.favorites.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.favorites.FavoriteItem
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.dto.FavoriteMediaItemDto
import tv.trakt.trakt.common.data.local.UserFavoritesLocalSource
import tv.trakt.trakt.common.data.remote.UserFavoritesRemoteSource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.model.sorting.SortOrder
import tv.trakt.trakt.common.model.sorting.SortType
import tv.trakt.trakt.common.model.sorting.Sorting

private const val PAGE_LIMIT = 250
private const val CURRENT_USER_ID = "me"

/**
 * Loads favorites ordered by the viewer's taste. The order spans movies and shows,
 * so it comes from one request and is never sorted again on the device.
 * The viewer's own favorites also update the local cache.
 */
internal class GetForYouFavoritesUseCase(
    private val remoteSource: UserFavoritesRemoteSource,
    private val localSource: UserFavoritesLocalSource,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    suspend fun getFavorites(
        mode: MediaMode,
        userId: String = CURRENT_USER_ID,
    ): ImmutableList<FavoriteItem> {
        val items = loadPages(userId)
            .asyncMap(::mapItem)
            .filterNotNull()
            .distinctBy { it.key }

        val shows = getLocalizedTitlesUseCase.localizeShows(
            items = items.filterIsInstance<FavoriteItem.ShowItem>(),
            show = { it.show },
            update = { item, show -> item.copy(show = show) },
        )
        val movies = getLocalizedTitlesUseCase.localizeMovies(
            items = items.filterIsInstance<FavoriteItem.MovieItem>(),
            movie = { it.movie },
            update = { item, movie -> item.copy(movie = movie) },
        )
        if (userId == CURRENT_USER_ID) {
            localSource.setShows(shows)
            localSource.setMovies(movies)
        }

        val localized = (shows + movies).associateBy { it.key }

        return items
            .filter {
                when (it) {
                    is FavoriteItem.ShowItem -> mode.isMediaOrShows
                    is FavoriteItem.MovieItem -> mode.isMediaOrMovies
                }
            }
            .map { localized[it.key] ?: it }
            .toImmutableList()
    }

    private suspend fun loadPages(
        userId: String,
        page: Int = 1,
    ): List<FavoriteMediaItemDto> {
        val items = remoteSource.getFavoriteMedia(
            userId = userId,
            extended = "full,colors",
            sorting = Sorting(type = SortType.ForYou, order = SortOrder.Desc),
            pagination = Pagination(page = page, limit = PAGE_LIMIT),
        )

        return when {
            items.size < PAGE_LIMIT -> items
            else -> items + loadPages(userId, page + 1)
        }
    }

    private fun mapItem(dto: FavoriteMediaItemDto): FavoriteItem? {
        val listedAt = dto.listedAt.toInstant()

        dto.show?.let {
            return FavoriteItem.ShowItem(
                show = Show.fromDto(it),
                rank = dto.rank,
                listedAt = listedAt,
            )
        }
        dto.movie?.let {
            return FavoriteItem.MovieItem(
                movie = Movie.fromDto(it),
                rank = dto.rank,
                listedAt = listedAt,
            )
        }
        return null
    }
}
