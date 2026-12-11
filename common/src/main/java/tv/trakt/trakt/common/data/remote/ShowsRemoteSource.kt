package tv.trakt.trakt.common.data.remote

import org.openapitools.client.apis.CalendarsApi
import org.openapitools.client.apis.RecommendationsApi
import org.openapitools.client.apis.ShowsApi
import tv.trakt.trakt.common.data.dto.AnticipatedShowDto
import tv.trakt.trakt.common.data.dto.TrendingShowDto
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.common.model.lists.ParentalGuideCategory
import tv.trakt.trakt.common.networking.AwardDto
import tv.trakt.trakt.common.networking.CalendarMediaDto
import tv.trakt.trakt.common.networking.CalendarShowDto
import tv.trakt.trakt.common.networking.CastCrewDto
import tv.trakt.trakt.common.networking.CommentDto
import tv.trakt.trakt.common.networking.ExternalShowRatingsDto
import tv.trakt.trakt.common.networking.ExtraVideoDto
import tv.trakt.trakt.common.networking.ListDto
import tv.trakt.trakt.common.networking.RecommendedShowDto
import tv.trakt.trakt.common.networking.SeasonDto
import tv.trakt.trakt.common.networking.ShowCalendarsDto
import tv.trakt.trakt.common.networking.ShowStatsDto
import tv.trakt.trakt.common.networking.ShowWatchedProgressDto
import tv.trakt.trakt.common.networking.api.v3.V3MediaInsightsApi
import tv.trakt.trakt.common.networking.api.v3.V3RecommendationsApi
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendationsRequest
import tv.trakt.trakt.common.networking.api.v3.model.V3SentimentResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3ShowRecommendationResponse
import java.time.Instant
import java.time.temporal.ChronoUnit.DAYS

class ShowsRemoteSource(
    private val showsApi: ShowsApi,
    private val calendarsApi: CalendarsApi,
    private val v3MediaInsightsApi: V3MediaInsightsApi,
    private val v3RecommendationsApi: V3RecommendationsApi,
    private val recommendationsApi: RecommendationsApi,
) {
    suspend fun getTrending(
        page: Int = 1,
        limit: Int,
        filters: GlobalFilter = GlobalFilter.Default,
        theme: String? = null,
    ): List<TrendingShowDto> {
        val response = showsApi.getShowsTrending(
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
            .map {
                TrendingShowDto(
                    watchers = it.watchers,
                    show = it.show,
                )
            }
    }

    suspend fun getPopular(
        page: Int = 1,
        limit: Int,
        filters: GlobalFilter = GlobalFilter.Default,
        theme: String? = null,
    ): List<ShowCalendarsDto> {
        val response = showsApi.getShowsPopular(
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
        filters: GlobalFilter = GlobalFilter.Default,
    ): List<V3ShowRecommendationResponse> {
        return v3RecommendationsApi.getShowRecommendations(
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
        filters: GlobalFilter = GlobalFilter.Default,
    ): List<V3ShowRecommendationResponse> {
        return v3RecommendationsApi.getAnticipatedShowRecommendations(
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

    suspend fun getRecommendedV2(limit: Int): List<RecommendedShowDto> {
        val response = recommendationsApi.getRecommendationsShowsRecommend(
            extended = "full,streaming_ids,colors",
            limit = limit,
            watchWindow = 25,
            ignoreWatched = true,
            ignoreCollected = true,
            ignoreWatchlisted = true,
            watchnow = null,
            genres = null,
            subgenres = null,
            years = null,
            ratings = null,
            startDate = null,
            endDate = null,
            runtimes = null,
            countries = null,
            certifications = null,
        )

        return response.body()
    }

    suspend fun getAnticipated(
        page: Int = 1,
        limit: Int,
        endDate: Instant? = null,
        filters: GlobalFilter = GlobalFilter.Default,
        theme: String? = null,
    ): List<AnticipatedShowDto> {
        val response = showsApi.getShowsAnticipated(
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
            endDate = endDate?.toString(),
        )

        return response.body()
            .map {
                AnticipatedShowDto(
                    listCount = it.listCount,
                    show = it.show,
                )
            }
    }

    suspend fun getReleases(
        startDate: Instant,
        days: Int,
        filters: GlobalFilter = GlobalFilter.Default,
    ): List<CalendarMediaDto> {
        val response = calendarsApi.getCalendarsReleasesHot(
            extended = "full,colors",
            startDate = startDate.truncatedTo(DAYS).toString(),
            endDate = null,
            days = days,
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
            startDate2 = null,
            type = "show",
            group = null,
        )

        return response.body()
    }

    suspend fun getReleasesPremieres(
        startDate: Instant,
        days: Int,
        filters: GlobalFilter = GlobalFilter.Default,
    ): List<CalendarShowDto> {
        return calendarsApi.getCalendarsReleasesHotPremieres(
            extended = "full,colors",
            startDate = startDate.truncatedTo(DAYS).toString(),
            endDate = null,
            days = days,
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
            startDate2 = null,
        ).body()
    }

    suspend fun getReleasesFinales(
        startDate: Instant,
        days: Int,
        filters: GlobalFilter = GlobalFilter.Default,
    ): List<CalendarShowDto> {
        return calendarsApi.getCalendarsReleasesHotFinales(
            extended = "full,colors",
            startDate = startDate.truncatedTo(DAYS).toString(),
            endDate = null,
            days = days,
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
            startDate2 = null,
        ).body()
    }

    suspend fun getShowDetails(showId: TraktId): ShowCalendarsDto {
        return getShowSummary(showId.value.toString())
    }

    suspend fun getShowDetails(showSlug: SlugId): ShowCalendarsDto {
        return getShowSummary(showSlug.value)
    }

    private suspend fun getShowSummary(id: String): ShowCalendarsDto {
        val response = showsApi.getShowsSummary(
            id = id,
            extended = "full,streaming_ids,colors",
        )

        return response.body()
    }

    suspend fun getExternalRatings(showId: TraktId): ExternalShowRatingsDto {
        val response = showsApi.getShowsRatings(
            id = showId.value.toString(),
            extended = "all",
        )

        return response.body()
    }

    suspend fun getStudios(showId: TraktId): List<String> {
        val response = showsApi.getShowsStudios(
            id = showId.value.toString(),
        )

        return response.body().map { it.name }
    }

    suspend fun getStats(showId: TraktId): ShowStatsDto {
        val response = showsApi.getShowsStats(
            id = showId.value.toString(),
        )

        return response.body()
    }

    suspend fun getCastCrew(
        showId: TraktId,
        guestStars: Boolean = false,
        extended: String? = null,
    ): CastCrewDto {
        return try {
            showsApi.getShowsPeople(
                id = showId.value.toString(),
                extended = extended ?: if (guestStars) "full,guest_stars,markdown" else "full,markdown",
            ).body()
        } catch (error: Exception) {
            if (error.getHttpCode() == 204) {
                return CastCrewDto()
            }
            throw error
        }
    }

    suspend fun getSentiments(showId: TraktId): V3SentimentResponse? {
        return try {
            v3MediaInsightsApi.getShowSentiment(showId)
        } catch (error: Exception) {
            // 404 means no sentiment data is available for this show, so we return null.
            if (error.getHttpCode() == 404) {
                return null
            }
            throw error
        }
    }

    suspend fun getRelated(
        showId: TraktId,
        limit: Int = 30,
        personalized: Boolean = false,
    ): List<ShowCalendarsDto> {
        val response = showsApi.getShowsRelated(
            id = showId.value.toString(),
            extended = "full,streaming_ids,colors",
            limit = limit,
            page = null,
            personalized = personalized.takeIf { it },
        )
        return response.body()
    }

    suspend fun getLists(
        showId: TraktId,
        type: String,
        limit: Int,
    ): List<ListDto> {
        val response = showsApi.getShowsLists(
            id = showId.value.toString(),
            type = type,
            extended = "images",
            page = null,
            limit = limit,
            sort = "popular",
        )

        return response.body()
    }

    suspend fun getComments(
        showId: TraktId,
        limit: Int,
        sort: String,
        language: String? = null,
        extended: String = "full,vip",
    ): List<CommentDto> {
        val response = showsApi.getShowsComments(
            id = showId.value.toString(),
            sort = sort,
            extended = extended,
            page = null,
            limit = limit.toString(),
            language = language,
        )

        return response.body()
    }

    suspend fun getExtras(showId: TraktId): List<ExtraVideoDto> {
        val response = showsApi.getShowsVideos(
            id = showId.value.toString(),
        )
        return response.body()
    }

    suspend fun getAwards(showId: TraktId): List<AwardDto> {
        val response = showsApi.getShowsAwards(
            id = showId.value.toString(),
        )
        return response.body()
    }

    suspend fun getSeasons(showId: TraktId): List<SeasonDto> {
        val response = showsApi.getShowsSeasons(
            id = showId.value.toString(),
            extended = "full",
        )
        return response.body()
    }

    suspend fun getWatchedProgress(showId: TraktId): ShowWatchedProgressDto {
        val response = showsApi.getShowsProgressWatched(
            id = showId.value.toString(),
            hidden = false,
            specials = false,
            countSpecials = false,
        )
        return response.body()
    }
}
