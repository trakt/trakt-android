package tv.trakt.trakt.common.data.remote

import org.openapitools.client.apis.UsersApi
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.common.model.lists.ParentalGuideCategory
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.model.sorting.ListsSorting
import tv.trakt.trakt.common.model.sorting.Sorting
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.common.networking.ListDto
import tv.trakt.trakt.common.networking.ListItemDto
import tv.trakt.trakt.common.networking.ListMediaItemDto
import tv.trakt.trakt.common.networking.ListMovieItemDto
import tv.trakt.trakt.common.networking.ListShowItemDto
import tv.trakt.trakt.common.networking.api.v3.V3ListsApi
import tv.trakt.trakt.common.networking.api.v3.model.V3MinimalList

class UserPersonalListsRemoteSource(
    private val usersApi: UsersApi,
    private val v3ListsApi: V3ListsApi,
) {
    suspend fun getPersonalLists(
        pagination: Pagination,
        userId: String = "me",
        sorting: ListsSorting? = null,
    ): List<ListDto> {
        val response = usersApi.getUsersListsPersonal(
            id = userId,
            extended = "images",
            sortBy = sorting?.type?.value,
            sortHow = sorting?.order?.value,
            page = pagination.page,
            limit = pagination.limit,
        )
        return response.body()
    }

    suspend fun getCollaborativeLists(
        collaborative: Boolean,
        pagination: Pagination,
        userId: String = "me",
        sorting: ListsSorting? = null,
    ): List<ListDto> {
        return v3ListsApi.getUserLists(
            userId = userId,
            collaborative = collaborative,
            extended = "images",
            sortBy = sorting?.type?.value,
            sortHow = sorting?.order?.value,
            pagination = pagination,
        )
    }

    suspend fun getPersonalListsMinimal(): List<V3MinimalList> {
        return v3ListsApi.getListsMinimal()
    }

    suspend fun getPersonalListItems(
        listId: TraktId,
        limit: Int,
        page: Int = 1,
        extended: String,
        sorting: Sorting,
        filters: GlobalFilter? = null,
    ): List<ListItemDto> {
        val response = usersApi.getUsersListsListItemsAll(
            id = "me",
            listId = listId.value.toString(),
            extended = extended,
            sortBy = sorting.type.value,
            sortHow = sorting.order.value,
            watchnow = filters?.watchnowParam,
            genres = filters?.genresParam,
            years = filters?.years?.let { "${it.first}-${it.second}" },
            subgenres = filters?.subgenre?.joinToString(","),
            ratings = filters?.ratingParam(RatingSource.Trakt),
            imdbRatings = filters?.ratingParam(RatingSource.Imdb),
            rtMeters = filters?.ratingParam(RatingSource.RottenTomatoes),
            rtUserMeters = filters?.ratingParam(RatingSource.RottenTomatoesAudience),
            startDate = null,
            endDate = null,
            runtimes = filters?.runtime?.let { "${it.first}-${it.second}" },
            page = page,
            limit = limit.toString(),
            countries = filters?.countriesParam,
            statuses = filters?.statusesParam,
            certifications = filters?.certificationsParam,
            parentalNudity = filters?.parentalParam(ParentalGuideCategory.Nudity),
            parentalViolence = filters?.parentalParam(ParentalGuideCategory.Violence),
            parentalProfanity = filters?.parentalParam(ParentalGuideCategory.Profanity),
            parentalAlcohol = filters?.parentalParam(ParentalGuideCategory.Alcohol),
            parentalFrightening = filters?.parentalParam(ParentalGuideCategory.Frightening),
            ignoreWatched = filters?.hideWatched,
            ignoreWatchlisted = filters?.hideWatchlist,
            ignoreCollected = null,
        )

        return response.body()
    }

    suspend fun getPersonalListMediaItems(
        listId: TraktId,
        limit: Int,
        page: Int = 1,
        extended: String,
        sorting: Sorting,
    ): List<ListMediaItemDto> {
        val response = usersApi.getUsersListsListItemsMedia(
            id = "me",
            listId = listId.value.toString(),
            extended = extended,
            sortBy = sorting.type.value,
            sortHow = sorting.order.value,
            page = page,
            limit = limit.toString(),
        )

        return response.body()
    }

    suspend fun getPersonalListShowItems(
        listId: TraktId,
        limit: Int?,
        page: Int = 1,
        extended: String,
        sorting: Sorting,
        filters: GlobalFilter? = null,
    ): List<ListShowItemDto> {
        val response = usersApi.getUsersListsListItemsShow(
            id = "me",
            listId = listId.value.toString(),
            extended = extended,
            sortBy = sorting.type.value,
            sortHow = sorting.order.value,
            watchnow = filters?.watchnowParam,
            genres = filters?.genresParam,
            years = filters?.years?.let { "${it.first}-${it.second}" },
            subgenres = filters?.subgenre?.joinToString(","),
            ratings = filters?.ratingParam(RatingSource.Trakt),
            imdbRatings = filters?.ratingParam(RatingSource.Imdb),
            rtMeters = filters?.ratingParam(RatingSource.RottenTomatoes),
            rtUserMeters = filters?.ratingParam(RatingSource.RottenTomatoesAudience),
            startDate = null,
            endDate = null,
            runtimes = filters?.runtime?.let { "${it.first}-${it.second}" },
            page = page,
            limit = when {
                limit == null -> "all"
                else -> limit.toString()
            },
            countries = filters?.countriesParam,
            statuses = filters?.statusesParam,
            certifications = filters?.certificationsParam,
            parentalNudity = filters?.parentalParam(ParentalGuideCategory.Nudity),
            parentalViolence = filters?.parentalParam(ParentalGuideCategory.Violence),
            parentalProfanity = filters?.parentalParam(ParentalGuideCategory.Profanity),
            parentalAlcohol = filters?.parentalParam(ParentalGuideCategory.Alcohol),
            parentalFrightening = filters?.parentalParam(ParentalGuideCategory.Frightening),
            ignoreWatched = filters?.hideWatched,
            ignoreWatchlisted = filters?.hideWatchlist,
            ignoreCollected = null,
        )

        return response.body()
    }

    suspend fun getPersonalListMovieItems(
        listId: TraktId,
        limit: Int?,
        page: Int = 1,
        extended: String,
        sorting: Sorting,
        filters: GlobalFilter? = null,
    ): List<ListMovieItemDto> {
        val response = usersApi.getUsersListsListItemsMovie(
            id = "me",
            listId = listId.value.toString(),
            extended = extended,
            sortBy = sorting.type.value,
            sortHow = sorting.order.value,
            watchnow = filters?.watchnowParam,
            genres = filters?.genresParam,
            years = filters?.years?.let { "${it.first}-${it.second}" },
            subgenres = filters?.subgenre?.joinToString(","),
            ratings = filters?.ratingParam(RatingSource.Trakt),
            imdbRatings = filters?.ratingParam(RatingSource.Imdb),
            rtMeters = filters?.ratingParam(RatingSource.RottenTomatoes),
            rtUserMeters = filters?.ratingParam(RatingSource.RottenTomatoesAudience),
            startDate = null,
            endDate = null,
            runtimes = filters?.runtime?.let { "${it.first}-${it.second}" },
            page = page,
            limit = when {
                limit == null -> "all"
                else -> limit.toString()
            },
            countries = filters?.countriesParam,
            statuses = filters?.statusesParam,
            certifications = filters?.certificationsParam,
            parentalNudity = filters?.parentalParam(ParentalGuideCategory.Nudity),
            parentalViolence = filters?.parentalParam(ParentalGuideCategory.Violence),
            parentalProfanity = filters?.parentalParam(ParentalGuideCategory.Profanity),
            parentalAlcohol = filters?.parentalParam(ParentalGuideCategory.Alcohol),
            parentalFrightening = filters?.parentalParam(ParentalGuideCategory.Frightening),
            ignoreWatched = filters?.hideWatched,
            ignoreWatchlisted = filters?.hideWatchlist,
            ignoreCollected = null,
        )

        return response.body()
    }

    suspend fun getShowLists(showId: TraktId): Set<TraktId> {
        val response = v3ListsApi.getShowMeLists(showId)
        return response.map { it.toTraktId() }.toSet()
    }

    suspend fun getMovieLists(movieId: TraktId): Set<TraktId> {
        val response = v3ListsApi.getMovieMeLists(movieId)
        return response.map { it.toTraktId() }.toSet()
    }

    suspend fun getSeasonLists(seasonId: TraktId): Set<TraktId> {
        val response = v3ListsApi.getSeasonMeLists(seasonId)
        return response.map { it.toTraktId() }.toSet()
    }

    suspend fun getEpisodeLists(episodeId: TraktId): Set<TraktId> {
        val response = v3ListsApi.getEpisodeMeLists(episodeId)
        return response.map { it.toTraktId() }.toSet()
    }
}
