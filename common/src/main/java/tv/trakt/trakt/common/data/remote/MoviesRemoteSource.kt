package tv.trakt.trakt.common.data.remote

import org.openapitools.client.apis.CalendarsApi
import org.openapitools.client.apis.MoviesApi
import org.openapitools.client.apis.RecommendationsApi
import tv.trakt.trakt.common.data.dto.AnticipatedMovieDto
import tv.trakt.trakt.common.data.dto.TrendingMovieDto
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.common.model.lists.ParentalGuideCategory
import tv.trakt.trakt.common.networking.AwardDto
import tv.trakt.trakt.common.networking.CalendarMediaDto
import tv.trakt.trakt.common.networking.CastCrewDto
import tv.trakt.trakt.common.networking.CommentDto
import tv.trakt.trakt.common.networking.ExternalMovieRatingsDto
import tv.trakt.trakt.common.networking.ExtraVideoDto
import tv.trakt.trakt.common.networking.ListDto
import tv.trakt.trakt.common.networking.MovieCalendarDto
import tv.trakt.trakt.common.networking.MovieStatsDto
import tv.trakt.trakt.common.networking.RecommendedMovieDto
import tv.trakt.trakt.common.networking.api.v3.V3MediaInsightsApi
import tv.trakt.trakt.common.networking.api.v3.V3RecommendationsApi
import tv.trakt.trakt.common.networking.api.v3.model.V3MovieRecommendationResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendationsRequest
import tv.trakt.trakt.common.networking.api.v3.model.V3SentimentResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3YouTubeSpecialResponse
import java.time.Instant
import java.time.temporal.ChronoUnit.DAYS
import java.util.Locale

class MoviesRemoteSource(
    private val moviesApi: MoviesApi,
    private val calendarsApi: CalendarsApi,
    private val v3MediaInsightsApi: V3MediaInsightsApi,
    private val v3RecommendationsApi: V3RecommendationsApi,
    private val recommendationsApi: RecommendationsApi,
) {
    suspend fun getTrending(
        page: Int = 1,
        limit: Int,
        filters: GlobalFilter = GlobalFilter.Default,
        subgenres: List<String>? = null,
        theme: String? = null,
    ): List<TrendingMovieDto> {
        val response = moviesApi.getMoviesTrending(
            extended = "full,streaming_ids,colors",
            page = page,
            limit = limit,
            theme = theme,
            watchnow = filters.watchnowParam,
            genres = filters.genresParam,
            subgenres = subgenres?.joinToString(","),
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
            ignoreWatched = filters.hideWatched,
            ignoreWatchlisted = filters.hideWatchlist,
            ignoreCollected = null,
            startDate = null,
            endDate = null,
            countries = filters.countriesParam,
            statuses = filters.statusesParam,
        )

        return response.body()
            .map {
                TrendingMovieDto(
                    watchers = it.watchers,
                    movie = it.movie,
                )
            }
    }

    suspend fun getPopular(
        page: Int = 1,
        limit: Int,
        filters: GlobalFilter = GlobalFilter.Default,
        theme: String? = null,
    ): List<MovieCalendarDto> {
        val response = moviesApi.getMoviesPopular(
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
            ignoreWatched = filters.hideWatched,
            ignoreWatchlisted = filters.hideWatchlist,
            ignoreCollected = null,
            startDate = null,
            endDate = null,
            countries = filters.countriesParam,
            statuses = filters.statusesParam,
        )

        return response.body()
    }

    suspend fun getRecommended(
        limit: Int,
        filters: GlobalFilter = GlobalFilter.Default,
    ): List<V3MovieRecommendationResponse> {
        return v3RecommendationsApi.getMovieRecommendations(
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
    ): List<V3MovieRecommendationResponse> {
        return v3RecommendationsApi.getAnticipatedMovieRecommendations(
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

    suspend fun getRecommendedV2(limit: Int): List<RecommendedMovieDto> {
        val response = recommendationsApi.getRecommendationsMoviesRecommend(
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
    ): List<AnticipatedMovieDto> {
        val response = moviesApi.getMoviesAnticipated(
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
            ignoreWatched = filters.hideWatched,
            ignoreWatchlisted = filters.hideWatchlist,
            ignoreCollected = null,
            startDate = null,
            endDate = endDate?.toString(),
            countries = filters.countriesParam,
            statuses = filters.statusesParam,
        )

        return response.body()
            .map {
                AnticipatedMovieDto(
                    listCount = it.listCount,
                    movie = it.movie,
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
            type = "movie",
            group = null,
        )

        return response.body()
    }

    suspend fun getDetails(movieId: TraktId): MovieCalendarDto {
        return getMovieSummary(movieId.value.toString())
    }

    suspend fun getDetails(movieSlug: SlugId): MovieCalendarDto {
        return getMovieSummary(movieSlug.value)
    }

    private suspend fun getMovieSummary(id: String): MovieCalendarDto {
        val response = moviesApi.getMoviesSummary(
            id = id,
            extended = "full,streaming_ids,colors",
        )

        return response.body()
    }

    suspend fun getExternalRatings(movieId: TraktId): ExternalMovieRatingsDto {
        val response = moviesApi.getMoviesRatings(
            id = movieId.value.toString(),
            extended = "all",
        )

        return response.body()
    }

    suspend fun getAwards(movieId: TraktId): List<AwardDto> {
        val response = moviesApi.getMoviesAwards(
            id = movieId.value.toString(),
        )
        return response.body()
    }

    suspend fun getStudios(movieId: TraktId): List<String> {
        val response = moviesApi.getMoviesStudios(
            id = movieId.value.toString(),
        )

        return response.body().map { it.name }
    }

    suspend fun getStats(movieId: TraktId): MovieStatsDto {
        val response = moviesApi.getMoviesStats(
            id = movieId.value.toString(),
        )

        return response.body()
    }

    suspend fun getExtras(movieId: TraktId): List<ExtraVideoDto> {
        val response = moviesApi.getMoviesVideos(
            id = movieId.value.toString(),
        )
        return response.body()
    }

    suspend fun getCastCrew(
        movieId: TraktId,
        extended: String = "full,markdown",
    ): CastCrewDto {
        return try {
            moviesApi.getMoviesPeople(
                id = movieId.value.toString(),
                extended = extended,
            ).body()
        } catch (error: Exception) {
            if (error.getHttpCode() == 204) {
                return CastCrewDto()
            }
            throw error
        }
    }

    suspend fun getRelated(
        movieId: TraktId,
        limit: Int = 30,
        personalized: Boolean = false,
    ): List<MovieCalendarDto> {
        val response = moviesApi.getMoviesRelated(
            id = movieId.value.toString(),
            extended = "full,streaming_ids,colors",
            limit = limit,
            page = null,
            personalized = personalized.takeIf { it },
        )
        return response.body()
    }

    suspend fun getSentiments(movieId: TraktId): V3SentimentResponse? {
        return try {
            v3MediaInsightsApi.getMovieSentiment(movieId)
        } catch (error: Exception) {
            // 404 means no sentiment data is available for this movie, so we return null.
            if (error.getHttpCode() == 404) {
                return null
            }
            throw error
        }
    }

    suspend fun getYouTubeSpecial(
        movieId: TraktId,
        locale: Locale,
    ): V3YouTubeSpecialResponse? {
        return try {
            v3MediaInsightsApi.getMovieYouTubeSpecial(movieId, locale)
        } catch (error: Exception) {
            // 404 means the movie has no free YouTube upload.
            if (error.getHttpCode() == 404) {
                return null
            }
            throw error
        }
    }

    suspend fun getComments(
        movieId: TraktId,
        limit: Int,
        sort: String,
        language: String? = null,
        extended: String = "full,vip",
    ): List<CommentDto> {
        val response = moviesApi.getMoviesComments(
            id = movieId.value.toString(),
            sort = sort,
            extended = extended,
            page = null,
            limit = limit.toString(),
            language = language,
        )

        return response.body()
    }

    suspend fun getLists(
        movieId: TraktId,
        type: String,
        limit: Int,
    ): List<ListDto> {
        val response = moviesApi.getMoviesLists(
            id = movieId.value.toString(),
            type = type,
            extended = "images",
            page = null,
            limit = limit,
            sort = "popular",
        )

        return response.body()
    }
}
