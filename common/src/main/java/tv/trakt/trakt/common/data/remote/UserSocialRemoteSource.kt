package tv.trakt.trakt.common.data.remote

import org.openapitools.client.apis.UsersApi
import org.openapitools.client.models.PostUsersFollow201Response
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.helpers.extensions.toZonedDateTime
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.common.model.lists.ParentalGuideCategory
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.networking.SocialActivityItemDto
import tv.trakt.trakt.common.networking.UserBlockedDto
import tv.trakt.trakt.common.networking.UserCommentsDto
import tv.trakt.trakt.common.networking.UserFollowRequestDto
import tv.trakt.trakt.common.networking.api.v3.V3UserApi
import tv.trakt.trakt.common.networking.api.v3.model.V3LeaderboardResponse
import tv.trakt.trakt.common.networking.helpers.CacheMarkerProvider
import java.time.Instant
import java.time.ZonedDateTime

class UserSocialRemoteSource(
    private val usersApi: UsersApi,
    private val v3UserApi: V3UserApi,
    private val cacheMarker: CacheMarkerProvider,
) {
    suspend fun getSocialActivity(
        page: Int? = null,
        limit: Int,
        type: String,
        filters: GlobalFilter?,
        extended: String = "full,colors,rating,vip",
    ): List<SocialActivityItemDto> {
        val response = usersApi.getUsersActivities(
            id = "me",
            type = type,
            page = page,
            limit = limit,
            extended = extended,
            watchnow = filters?.watchnowParam,
            genres = filters?.genresParam,
            subgenres = filters?.subgenre?.joinToString(","),
            years = filters?.years?.let { "${it.first}-${it.second}" },
            ratings = filters?.ratingParam(RatingSource.Trakt),
            imdbRatings = filters?.ratingParam(RatingSource.Imdb),
            rtMeters = filters?.ratingParam(RatingSource.RottenTomatoes),
            rtUserMeters = filters?.ratingParam(RatingSource.RottenTomatoesAudience),
            runtimes = filters?.runtime?.let { "${it.first}-${it.second}" },
            countries = filters?.countriesParam,
            statuses = filters?.statusesParam,
            certifications = filters?.certificationsParam,
            parentalNudity = filters?.parentalParam(ParentalGuideCategory.Nudity),
            parentalViolence = filters?.parentalParam(ParentalGuideCategory.Violence),
            parentalProfanity = filters?.parentalParam(ParentalGuideCategory.Profanity),
            parentalAlcohol = filters?.parentalParam(ParentalGuideCategory.Alcohol),
            parentalFrightening = filters?.parentalParam(ParentalGuideCategory.Frightening),
            startDate = null,
            endDate = null,
            ignoreWatched = filters?.hideWatched,
            ignoreWatchlisted = filters?.hideWatchlist,
            ignoreCollected = null,
        ).body()

        return response
    }

    suspend fun getFollowers(
        userId: String,
        extended: String?,
    ): Map<UserCommentsDto, ZonedDateTime> {
        val response = usersApi.getUsersFollowers(
            id = userId,
            extended = extended,
        ).body()

        return response
            .sortedByDescending { it.followedAt }
            .associate {
                val followedAt = it.followedAt.toZonedDateTime()
                it.user to followedAt
            }
    }

    suspend fun getFollowing(
        userId: String,
        extended: String?,
    ): Map<UserCommentsDto, ZonedDateTime> {
        val response = usersApi.getUsersFollowing(
            id = userId,
            extended = extended,
        ).body()

        return response
            .sortedByDescending { it.followedAt }
            .associate {
                val followedAt = it.followedAt.toZonedDateTime()
                it.user to followedAt
            }
    }

    suspend fun getFriends(
        userId: String,
        extended: String?,
    ): List<UserCommentsDto> {
        val response = usersApi.getUsersFriends(
            id = userId,
            extended = extended,
        ).body()

        return response
            .sortedByDescending { it.friendsAt }
            .map { it.user }
    }

    suspend fun getRequests(extended: String?): List<UserFollowRequestDto> {
        val response = usersApi.getUsersRequestsFollow(
            extended = extended,
        ).body()

        return response
            .sortedByDescending { it.requestedAt }
    }

    suspend fun getLeaderboard(pagination: Pagination): V3LeaderboardResponse {
        return v3UserApi.getLeaderboard(pagination)
    }

    suspend fun approveRequest(requestId: Int) {
        usersApi.postUsersRequestsApprove(
            id = requestId.toString(),
            extended = null,
            body = null,
        ).also {
            cacheMarker.invalidate()
        }
    }

    suspend fun rejectRequest(requestId: Int) {
        usersApi.deleteUsersRequestsDeny(
            id = requestId.toString(),
        ).also {
            cacheMarker.invalidate()
        }
    }

    suspend fun followUser(userId: String): PostUsersFollow201Response {
        return usersApi.postUsersFollow(
            id = userId,
            body = null,
        )
            .body()
            .also {
                cacheMarker.invalidate()
            }
    }

    suspend fun unfollowUser(userId: String) {
        usersApi.deleteUsersUnfollow(
            id = userId,
        ).also {
            cacheMarker.invalidate()
        }
    }

    suspend fun getBlockedUsers(): Map<UserBlockedDto, Instant> {
        return usersApi.getUsersBlocked().body()
            .sortedByDescending { it.blockedAt }
            .associate {
                val blockedAt = it.blockedAt.toInstant()
                it.user to blockedAt
            }
    }

    suspend fun blockUser(userId: String) {
        usersApi.postUsersBlock(
            id = userId,
            body = null,
        ).also {
            cacheMarker.invalidate()
        }
    }

    suspend fun unblockUser(userId: String) {
        usersApi.deleteUsersUnblock(
            id = userId,
        ).also {
            cacheMarker.invalidate()
        }
    }
}
