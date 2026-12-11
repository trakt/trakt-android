package tv.trakt.trakt.common.data.remote

import org.openapitools.client.apis.MediaApi
import tv.trakt.trakt.common.data.dto.MediaMatchDto
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.common.model.lists.ParentalGuideCategory
import tv.trakt.trakt.common.networking.AnticipatedMediaDto
import tv.trakt.trakt.common.networking.PopularMediaDto
import tv.trakt.trakt.common.networking.TrendingMediaDto
import tv.trakt.trakt.common.networking.api.v3.V3RecommendationsApi
import tv.trakt.trakt.common.networking.api.v3.model.V3MediaRecommendationResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendationReasonsResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendationsRequest

class MediaRemoteSource(
    private val mediaApi: MediaApi,
    private val v3RecommendationsApi: V3RecommendationsApi,
) {
    suspend fun getTrending(
        page: Int = 1,
        limit: Int,
        filters: GlobalFilter,
        theme: String? = null,
    ): List<TrendingMediaDto> {
        val response = mediaApi.getMediaTrending(
            extended = "full,streaming_ids,colors",
            page = page,
            limit = limit,
            theme = theme,
            watchnow = filters.watchnowParam,
            genres = filters.genresParam,
            subgenres = filters.subgenre?.joinToString(","),
            years = filters.years?.let { "${it.first}-${it.second}" },
            ratings = filters.ratingParam(RatingSource.Trakt),
            imdbRatings = filters.ratingParam(RatingSource.Imdb),
            rtMeters = filters.ratingParam(RatingSource.RottenTomatoes),
            rtUserMeters = filters.ratingParam(RatingSource.RottenTomatoesAudience),
            runtimes = filters.runtime?.let { "${it.first}-${it.second}" },
            certifications = filters.certificationsParam,
            parentalNudity = filters.parentalParam(ParentalGuideCategory.Nudity),
            parentalViolence = filters.parentalParam(ParentalGuideCategory.Violence),
            parentalProfanity = filters.parentalParam(ParentalGuideCategory.Profanity),
            parentalAlcohol = filters.parentalParam(ParentalGuideCategory.Alcohol),
            parentalFrightening = filters.parentalParam(ParentalGuideCategory.Frightening),
            countries = filters.countriesParam,
            statuses = filters.statusesParam,
            ignoreWatched = filters.hideWatched,
            ignoreWatchlisted = filters.hideWatchlist,
            ignoreCollected = null,
            startDate = null,
            endDate = null,
        )

        return response.body()
    }

    suspend fun getPopular(
        page: Int = 1,
        limit: Int,
        filters: GlobalFilter,
        theme: String? = null,
    ): List<PopularMediaDto> {
        val response = mediaApi.getMediaPopular(
            extended = "full,streaming_ids,colors",
            page = page,
            limit = limit,
            theme = theme,
            watchnow = filters.watchnowParam,
            genres = filters.genresParam,
            subgenres = filters.subgenre?.joinToString(","),
            years = filters.years?.let { "${it.first}-${it.second}" },
            ratings = filters.ratingParam(RatingSource.Trakt),
            imdbRatings = filters.ratingParam(RatingSource.Imdb),
            rtMeters = filters.ratingParam(RatingSource.RottenTomatoes),
            rtUserMeters = filters.ratingParam(RatingSource.RottenTomatoesAudience),
            runtimes = filters.runtime?.let { "${it.first}-${it.second}" },
            certifications = filters.certificationsParam,
            parentalNudity = filters.parentalParam(ParentalGuideCategory.Nudity),
            parentalViolence = filters.parentalParam(ParentalGuideCategory.Violence),
            parentalProfanity = filters.parentalParam(ParentalGuideCategory.Profanity),
            parentalAlcohol = filters.parentalParam(ParentalGuideCategory.Alcohol),
            parentalFrightening = filters.parentalParam(ParentalGuideCategory.Frightening),
            countries = filters.countriesParam,
            statuses = filters.statusesParam,
            ignoreWatched = filters.hideWatched,
            ignoreWatchlisted = filters.hideWatchlist,
            ignoreCollected = null,
            startDate = null,
            endDate = null,
        )

        return response.body()
    }

    suspend fun getAnticipated(
        page: Int = 1,
        limit: Int,
        filters: GlobalFilter,
        theme: String? = null,
    ): List<AnticipatedMediaDto> {
        val response = mediaApi.getMediaAnticipated(
            extended = "full,streaming_ids,colors",
            page = page,
            limit = limit,
            theme = theme,
            watchnow = filters.watchnowParam,
            genres = filters.genresParam,
            subgenres = filters.subgenre?.joinToString(","),
            years = filters.years?.let { "${it.first}-${it.second}" },
            ratings = filters.ratingParam(RatingSource.Trakt),
            imdbRatings = filters.ratingParam(RatingSource.Imdb),
            rtMeters = filters.ratingParam(RatingSource.RottenTomatoes),
            rtUserMeters = filters.ratingParam(RatingSource.RottenTomatoesAudience),
            runtimes = filters.runtime?.let { "${it.first}-${it.second}" },
            certifications = filters.certificationsParam,
            parentalNudity = filters.parentalParam(ParentalGuideCategory.Nudity),
            parentalViolence = filters.parentalParam(ParentalGuideCategory.Violence),
            parentalProfanity = filters.parentalParam(ParentalGuideCategory.Profanity),
            parentalAlcohol = filters.parentalParam(ParentalGuideCategory.Alcohol),
            parentalFrightening = filters.parentalParam(ParentalGuideCategory.Frightening),
            countries = filters.countriesParam,
            statuses = filters.statusesParam,
            ignoreWatched = filters.hideWatched,
            ignoreWatchlisted = filters.hideWatchlist,
            ignoreCollected = null,
            startDate = null,
            endDate = null,
        )

        return response.body()
    }

    suspend fun getRecommended(
        limit: Int,
        filters: GlobalFilter,
    ): List<V3MediaRecommendationResponse> {
        return v3RecommendationsApi.getMediaRecommendations(
            V3RecommendationsRequest(
                limit = limit,
                extended = "full,streaming_ids,colors",
                watchWindow = 25,
                watchnow = filters.watchnowParam,
                genres = filters.genresParam,
                subgenres = filters.subgenre?.joinToString(","),
                years = filters.years?.let { "${it.first}-${it.second}" },
                ratings = filters.ratingParam(RatingSource.Trakt),
                imdbRatings = filters.ratingParam(RatingSource.Imdb),
                rtMeters = filters.ratingParam(RatingSource.RottenTomatoes),
                rtUserMeters = filters.ratingParam(RatingSource.RottenTomatoesAudience),
                runtimes = filters.runtime?.let { "${it.first}-${it.second}" },
                certifications = filters.certificationsParam,
                parentalNudity = filters.parentalParam(ParentalGuideCategory.Nudity),
                parentalViolence = filters.parentalParam(ParentalGuideCategory.Violence),
                parentalProfanity = filters.parentalParam(ParentalGuideCategory.Profanity),
                parentalAlcohol = filters.parentalParam(ParentalGuideCategory.Alcohol),
                parentalFrightening = filters.parentalParam(ParentalGuideCategory.Frightening),
                countries = filters.countriesParam,
                statuses = filters.statusesParam,
                ignoreWatched = true,
                ignoreWatchlisted = filters.hideWatchlist,
                ignoreCollected = true,
            ),
        )
    }

    suspend fun getAnticipatedRecommended(
        limit: Int,
        page: Int = 1,
        filters: GlobalFilter,
    ): List<V3MediaRecommendationResponse> {
        return v3RecommendationsApi.getAnticipatedMediaRecommendations(
            V3RecommendationsRequest(
                limit = limit,
                page = page,
                extended = "full,streaming_ids,colors",
                watchnow = filters.watchnowParam,
                genres = filters.genresParam,
                subgenres = filters.subgenre?.joinToString(","),
                years = filters.years?.let { "${it.first}-${it.second}" },
                ratings = filters.ratingParam(RatingSource.Trakt),
                imdbRatings = filters.ratingParam(RatingSource.Imdb),
                rtMeters = filters.ratingParam(RatingSource.RottenTomatoes),
                rtUserMeters = filters.ratingParam(RatingSource.RottenTomatoesAudience),
                runtimes = filters.runtime?.let { "${it.first}-${it.second}" },
                certifications = filters.certificationsParam,
                parentalNudity = filters.parentalParam(ParentalGuideCategory.Nudity),
                parentalViolence = filters.parentalParam(ParentalGuideCategory.Violence),
                parentalProfanity = filters.parentalParam(ParentalGuideCategory.Profanity),
                parentalAlcohol = filters.parentalParam(ParentalGuideCategory.Alcohol),
                parentalFrightening = filters.parentalParam(ParentalGuideCategory.Frightening),
                countries = filters.countriesParam,
                statuses = filters.statusesParam,
                ignoreWatched = true,
                ignoreWatchlisted = filters.hideWatchlist,
                ignoreCollected = true,
            ),
        )
    }

    suspend fun getMatch(
        type: MediaType,
        mediaId: TraktId,
    ): MediaMatchDto {
        return v3RecommendationsApi.getMediaMatch(type = type, mediaId = mediaId)
    }

    suspend fun getRecommendationReasons(
        type: MediaType,
        mediaId: TraktId,
    ): V3RecommendationReasonsResponse {
        return v3RecommendationsApi.getRecommendationReasons(type = type, mediaId = mediaId)
    }
}
