package tv.trakt.trakt.common.data.remote

import org.openapitools.client.apis.UsersApi
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.networking.UserRatingDto

private const val RATINGS_PAGE_LIMIT = 250

class UserRatingsRemoteSource(
    private val usersApi: UsersApi,
) {
    suspend fun getRatingsShows(): List<UserRatingDto> {
        return getAllPages { page ->
            usersApi.getUsersRatingsShows(
                id = "me",
                extended = null,
                page = page,
                limit = RATINGS_PAGE_LIMIT,
            ).body()
        }
    }

    suspend fun getRatingsMovies(): List<UserRatingDto> {
        return getAllPages { page ->
            usersApi.getUsersRatingsMovies(
                id = "me",
                extended = null,
                page = page,
                limit = RATINGS_PAGE_LIMIT,
            ).body()
        }
    }

    suspend fun getRatingsEpisodes(): List<UserRatingDto> {
        return getAllPages { page ->
            usersApi.getUsersRatingsEpisodes(
                id = "me",
                extended = null,
                page = page,
                limit = RATINGS_PAGE_LIMIT,
            ).body()
        }
    }

    suspend fun getRatingsSeasons(): List<UserRatingDto> {
        return getAllPages { page ->
            usersApi.getUsersRatingsTypedRating(
                id = "me",
                type = "seasons",
                rating = "",
                extended = null,
                page = page,
                limit = RATINGS_PAGE_LIMIT,
            ).body()
        }
    }

    suspend fun getAllRatings(pagination: Pagination): List<UserRatingDto> {
        val response = usersApi.getUsersRatingsAll(
            id = "me",
            extended = "full,colors",
            page = pagination.page,
            limit = pagination.limit,
        )

        return response.body()
    }

    private suspend fun getAllPages(getPage: suspend (page: Int) -> List<UserRatingDto>): List<UserRatingDto> {
        val items = mutableListOf<UserRatingDto>()
        var page = 1

        while (true) {
            val pageItems = getPage(page)
            if (pageItems.isEmpty()) {
                break
            }
            items += pageItems
            page++
        }

        return items
    }
}
