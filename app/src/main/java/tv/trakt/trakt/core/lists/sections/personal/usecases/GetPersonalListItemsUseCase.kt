package tv.trakt.trakt.core.lists.sections.personal.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.data.remote.UserPersonalListsRemoteSource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.MediaMode.Media
import tv.trakt.trakt.common.model.MediaMode.Movies
import tv.trakt.trakt.common.model.MediaMode.Shows
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.model.sorting.Sorting
import tv.trakt.trakt.common.networking.ListItemDto
import tv.trakt.trakt.core.lists.model.CustomListItem
import tv.trakt.trakt.core.lists.usecases.LocalizeListItemsUseCase

internal class GetPersonalListItemsUseCase(
    private val remoteSource: UserPersonalListsRemoteSource,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val localizeListItemsUseCase: LocalizeListItemsUseCase,
) {
    suspend fun getItems(
        listId: TraktId,
        limit: Int,
        filter: GlobalFilter,
        sorting: Sorting,
    ): ImmutableList<CustomListItem> {
        return remoteSource.getPersonalListItems(
            listId = listId,
            limit = limit,
            page = 1,
            extended = "full,colors",
            sorting = sorting,
            filters = filter,
        )
            .asyncMap(::mapListItem)
            .distinctBy { it.key }
            .filter {
                when (filter.mode) {
                    Media -> true
                    Shows -> it is CustomListItem.ShowItem
                    Movies -> it is CustomListItem.MovieItem
                }
            }.localized().toImmutableList()
    }

    suspend fun getRemoteItems(
        listId: TraktId,
        page: Int,
        limit: Int,
        filter: GlobalFilter,
        sorting: Sorting,
    ): ImmutableList<CustomListItem> {
        val (showsRatings, moviesRatings, episodesRatings) =
            loadUserRatingsUseCase.loadAllIfNeeded()

        return when (filter.mode) {
            Media -> {
                getRemoteAllItems(
                    listId = listId,
                    page = page,
                    limit = limit,
                    filter = filter,
                    sorting = sorting,
                    showsRatings = showsRatings,
                    moviesRatings = moviesRatings,
                    episodesRatings = episodesRatings,
                )
            }

            Shows -> {
                getRemoteShowItems(
                    listId = listId,
                    page = page,
                    limit = limit,
                    filter = filter,
                    sorting = sorting,
                    showsRatings = showsRatings,
                )
            }

            Movies -> {
                getRemoteMovieItems(
                    listId = listId,
                    page = page,
                    limit = limit,
                    filter = filter,
                    sorting = sorting,
                    moviesRatings = moviesRatings,
                )
            }
        }
    }

    private suspend fun getRemoteMovieItems(
        listId: TraktId,
        page: Int,
        limit: Int,
        filter: GlobalFilter,
        sorting: Sorting,
        moviesRatings: ImmutableMap<TraktId, UserRating>,
    ): ImmutableList<CustomListItem> {
        return remoteSource.getPersonalListMovieItems(
            listId = listId,
            limit = limit,
            page = page,
            extended = "full,colors",
            sorting = sorting,
            filters = filter,
        ).asyncMap {
            val movie = Movie.fromDto(it.movie)
            val listedAt = it.listedAt.toInstant()
            CustomListItem.MovieItem(
                itemId = it.id,
                rank = it.rank,
                movie = movie,
                listedAt = listedAt,
                userRating = moviesRatings[movie.ids.trakt],
            )
        }.localized().toImmutableList()
    }

    private suspend fun getRemoteShowItems(
        listId: TraktId,
        page: Int,
        limit: Int,
        filter: GlobalFilter,
        sorting: Sorting,
        showsRatings: ImmutableMap<TraktId, UserRating>,
    ): ImmutableList<CustomListItem> {
        return remoteSource.getPersonalListShowItems(
            listId = listId,
            limit = limit,
            page = page,
            extended = "full,colors",
            sorting = sorting,
            filters = filter,
        ).asyncMap {
            val show = Show.fromDto(it.show)
            val listedAt = it.listedAt.toInstant()
            CustomListItem.ShowItem(
                itemId = it.id,
                rank = it.rank,
                show = show,
                listedAt = listedAt,
                userRating = showsRatings[show.ids.trakt],
            )
        }.localized().toImmutableList()
    }

    private suspend fun getRemoteAllItems(
        listId: TraktId,
        page: Int,
        limit: Int,
        filter: GlobalFilter,
        sorting: Sorting,
        showsRatings: ImmutableMap<TraktId, UserRating>,
        moviesRatings: ImmutableMap<TraktId, UserRating>,
        episodesRatings: ImmutableMap<TraktId, UserRating>,
    ): ImmutableList<CustomListItem> {
        return remoteSource.getPersonalListItems(
            listId = listId,
            limit = limit,
            page = page,
            extended = "full,colors",
            sorting = sorting,
            filters = filter,
        )
            .asyncMap {
                mapListItem(
                    dto = it,
                    showsRatings = showsRatings,
                    moviesRatings = moviesRatings,
                    episodesRatings = episodesRatings,
                )
            }
            .localized()
            .toImmutableList()
    }

    private fun mapListItem(
        dto: ListItemDto,
        showsRatings: ImmutableMap<TraktId, UserRating>? = null,
        moviesRatings: ImmutableMap<TraktId, UserRating>? = null,
        episodesRatings: ImmutableMap<TraktId, UserRating>? = null,
    ): CustomListItem {
        return when (dto.type.value) {
            MediaType.Show.value -> {
                val show = Show.fromDto(requireNotNull(dto.show))
                CustomListItem.ShowItem(
                    itemId = dto.id,
                    rank = dto.rank,
                    show = show,
                    listedAt = dto.listedAt.toInstant(),
                    userRating = showsRatings?.get(show.ids.trakt),
                )
            }
            MediaType.Movie.value -> {
                val movie = Movie.fromDto(requireNotNull(dto.movie))
                CustomListItem.MovieItem(
                    itemId = dto.id,
                    rank = dto.rank,
                    movie = movie,
                    listedAt = dto.listedAt.toInstant(),
                    userRating = moviesRatings?.get(movie.ids.trakt),
                )
            }
            MediaType.Season.value -> {
                CustomListItem.SeasonItem(
                    itemId = dto.id,
                    rank = dto.rank,
                    season = Season.fromDto(requireNotNull(dto.season)),
                    show = Show.fromDto(requireNotNull(dto.show)),
                    listedAt = dto.listedAt.toInstant(),
                    userRating = null,
                )
            }
            MediaType.Episode.value -> {
                val show = Show.fromDto(requireNotNull(dto.show))
                val episode = Episode.fromDto(requireNotNull(dto.episode))
                CustomListItem.EpisodeItem(
                    itemId = dto.id,
                    rank = dto.rank,
                    episode = episode,
                    show = show,
                    listedAt = dto.listedAt.toInstant(),
                    userRating = episodesRatings?.get(episode.ids.trakt),
                )
            }
            else -> {
                throw IllegalArgumentException("Unknown media type: ${dto.type}")
            }
        }
    }

    private suspend fun List<CustomListItem>.localized(): List<CustomListItem> {
        return localizeListItemsUseCase.localize(this)
    }
}
