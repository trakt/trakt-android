package tv.trakt.trakt.common.data.remote

import org.openapitools.client.apis.SyncApi
import org.openapitools.client.apis.UsersApi
import org.openapitools.client.models.PostUsersReportRequest
import org.openapitools.client.models.PutUsersAvatarRequest
import org.openapitools.client.models.PutUsersAvatarRequestUser
import org.openapitools.client.models.PutUsersCoverRequest
import org.openapitools.client.models.PutUsersSaveSettingsRequest
import org.openapitools.client.models.PutUsersSaveSettingsRequestBrowsing
import org.openapitools.client.models.PutUsersSaveSettingsRequestBrowsingGenres
import org.openapitools.client.models.PutUsersSaveSettingsRequestBrowsingSpoilers
import org.openapitools.client.models.PutUsersSaveSettingsRequestBrowsingSpoilers.Episodes
import org.openapitools.client.models.PutUsersSaveSettingsRequestBrowsingSpoilers.Movies
import org.openapitools.client.models.PutUsersSaveSettingsRequestBrowsingSpoilers.Shows
import org.openapitools.client.models.PutUsersSaveSettingsRequestBrowsingWatchnow
import org.openapitools.client.models.PutUsersSaveSettingsRequestUser
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.networking.CommentAllDto
import tv.trakt.trakt.common.networking.DroppedItemDto
import tv.trakt.trakt.common.networking.SyncLibraryMediaDto
import tv.trakt.trakt.common.networking.UserStatsDto
import tv.trakt.trakt.common.networking.UserWatchingDto
import tv.trakt.trakt.common.networking.api.v3.V3UserApi
import tv.trakt.trakt.common.networking.api.v3.model.V3DeletePushTokenRequest
import tv.trakt.trakt.common.networking.api.v3.model.V3PushTokenRequest
import tv.trakt.trakt.common.networking.api.v3.model.V3SyncConnectionResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3UserMatchResponse
import tv.trakt.trakt.common.networking.helpers.CacheMarkerProvider
import java.time.YearMonth

// Order is not guaranteed to be stable between pages, so smaller pages can repeat some movies and
// skip others. The limit is high enough to fit nearly every history in a single page.
internal const val WATCHED_MOVIES_LIMIT = 10_000

class UserRemoteSource(
    private val usersApi: UsersApi,
    private val v3UserApi: V3UserApi,
    private val syncApi: SyncApi,
    private val cacheMarkerProvider: CacheMarkerProvider,
) {
    suspend fun getProfile(): User {
        val response = usersApi.getUsersSettings(
            extended = "browsing",
        ).body()

        return User.fromDto(response)
    }

    suspend fun getUserProfile(userId: TraktId): User {
        val response = usersApi.getUsersProfile(
            id = userId.value.toString(),
            extended = "full,vip",
        ).body()

        return User.fromDto(response)
    }

    suspend fun getStats(userId: String): UserStatsDto? {
        val response = usersApi.getUsersStats(
            id = userId,
        )
        // 204 means no precomputed stats are available.
        return when {
            response.status == 204 -> null
            else -> response.body()
        }
    }

    suspend fun getMonthReviewPlays(
        userSlug: String,
        month: YearMonth,
    ): Int {
        val response = usersApi.getUsersMonthInReview(
            id = userSlug,
            year = month.year,
            month = month.monthValue,
        ).body()

        return response.stats.all.playCounts.total.toInt()
    }

    suspend fun getWatchingNow(): UserWatchingDto? {
        val response = usersApi.getUsersWatching(
            id = "me",
            extended = "full,colors",
        )
        return when {
            response.status == 204 -> null
            else -> response.body()
        }
    }

    suspend fun getSyncConnections(): List<V3SyncConnectionResponse> {
        return v3UserApi.getSyncConnections()
    }

    /**
     * @param type `movie` or `show` limits the score to one media type. Null counts both.
     */
    suspend fun getUserMatch(
        userSlug: SlugId,
        type: String?,
    ): V3UserMatchResponse {
        return v3UserApi.getUserMatch(userSlug.value, type)
    }

    suspend fun updateProfileLocation(location: String?) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                user = PutUsersSaveSettingsRequestUser(
                    location = location,
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateProfileDisplayName(displayName: String?) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                user = PutUsersSaveSettingsRequestUser(
                    name = displayName,
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateProfileUsername(username: String) {
        v3UserApi.putUsername(username)
        cacheMarkerProvider.invalidate()
    }

    suspend fun updateProfileEmail(email: String) {
        v3UserApi.putEmail(email)
        cacheMarkerProvider.invalidate()
    }

    suspend fun updateProfileAbout(about: String?) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                user = PutUsersSaveSettingsRequestUser(
                    about = about,
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateMultiplePlays(enabled: Boolean) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                browsing = PutUsersSaveSettingsRequestBrowsing(
                    watchOnlyOnce = !enabled,
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateRatingPrompts(enabled: Boolean) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                browsing = PutUsersSaveSettingsRequestBrowsing(
                    showRatingPrompt = enabled,
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateHideSpoilers(hidden: Boolean) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                browsing = PutUsersSaveSettingsRequestBrowsing(
                    spoilers = PutUsersSaveSettingsRequestBrowsingSpoilers(
                        episodes = if (hidden) Episodes.HIDE else Episodes.SHOW,
                        shows = if (hidden) Shows.HIDE else Shows.SHOW,
                        movies = if (hidden) Movies.HIDE else Movies.SHOW,
                    ),
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateGenres(
        liked: List<MediaGenre>,
        disliked: List<MediaGenre>,
    ) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                browsing = PutUsersSaveSettingsRequestBrowsing(
                    genres = PutUsersSaveSettingsRequestBrowsingGenres(
                        favorites = liked.map { it.slug },
                        disliked = disliked.map { it.slug },
                    ),
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateStreamingCountry(country: String) {
        updateWatchnow(PutUsersSaveSettingsRequestBrowsingWatchnow(country = country))
    }

    suspend fun updateStreamingFavorites(favorites: List<String>) {
        updateWatchnow(PutUsersSaveSettingsRequestBrowsingWatchnow(favorites = favorites))
    }

    private suspend fun updateWatchnow(watchnow: PutUsersSaveSettingsRequestBrowsingWatchnow) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                browsing = PutUsersSaveSettingsRequestBrowsing(
                    watchnow = watchnow,
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updatePrivateAccount(enabled: Boolean) {
        usersApi.putUsersSaveSettings(
            putUsersSaveSettingsRequest = PutUsersSaveSettingsRequest(
                user = PutUsersSaveSettingsRequestUser(
                    private = enabled,
                ),
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateCoverImage(
        mediaId: TraktId?,
        mediaType: MediaType?,
    ) {
        if (mediaId == null || mediaType == null) {
            // Clear the custom cover image
            usersApi.putUsersCover(
                putUsersCoverRequest = PutUsersCoverRequest(
                    coverId = 0,
                    coverType = PutUsersCoverRequest.CoverType.SHOW,
                ),
            )
            cacheMarkerProvider.invalidate()
            return
        }

        usersApi.putUsersCover(
            putUsersCoverRequest = PutUsersCoverRequest(
                coverId = mediaId.value,
                coverType = when (mediaType) {
                    MediaType.Show -> PutUsersCoverRequest.CoverType.SHOW
                    MediaType.Movie -> PutUsersCoverRequest.CoverType.MOVIE
                    MediaType.Episode -> PutUsersCoverRequest.CoverType.EPISODE
                    else -> throw IllegalStateException("Unsupported media type for cover image: $mediaType")
                },
            ),
        )

        cacheMarkerProvider.invalidate()
    }

    suspend fun updateAvatar(avatar: String) {
        usersApi.putUsersAvatar(
            putUsersAvatarRequest = PutUsersAvatarRequest(
                user = PutUsersAvatarRequestUser(
                    avatar = avatar,
                ),
            ),
        )
    }

    suspend fun removeAvatar() {
        usersApi.deleteUsersRemoveAvatar()
    }

    suspend fun postPushToken(
        token: String,
        deviceId: String,
    ) {
        v3UserApi.postPushToken(
            V3PushTokenRequest(
                token = token,
                deviceId = deviceId,
                platform = "android",
            ),
        )
    }

    suspend fun deletePushToken(deviceId: String) {
        v3UserApi.deletePushToken(
            V3DeletePushTokenRequest(deviceId = deviceId),
        )
    }

    suspend fun getWatchedMovies(pagination: Pagination): Map<String, List<String>> {
        val response = usersApi.getUsersWatchedMinimalMovies(
            id = "me",
            extended = "min",
            page = pagination.page,
            limit = pagination.limit,
        )

        return response.body()
    }

    suspend fun getWatchedShows(pagination: Pagination): Map<String, Map<String, Map<String, List<String>>>> {
        val response = usersApi.getUsersWatchedMinimalShows(
            id = "me",
            extended = "min",
            specials = true,
            seasonNumbers = true,
            page = pagination.page,
            limit = pagination.limit,
        )

        return response.body()
    }

    suspend fun getLibrary(
        extended: String? = null,
        availableOn: String? = null,
        page: Int,
        limit: Int,
    ): List<SyncLibraryMediaDto> {
        val response = syncApi.getSyncCollectionMedia(
            extended = extended ?: "",
            availableOn = availableOn,
            page = page,
            limit = limit,
        )
        return response.body()
    }

    suspend fun getDroppedShows(
        page: Int,
        limit: Int,
    ): List<DroppedItemDto> {
        val response = usersApi.getUsersHiddenDropped(
            page = page,
            limit = limit,
            extended = "full,colors",
        )
        return response.body()
    }

    suspend fun getComments(
        page: Int,
        limit: Int,
    ): List<CommentAllDto> {
        val response = usersApi.getUsersComments(
            id = "me",
            page = page,
            limit = limit,
            commentType = "all",
            type = "all",
            extended = "full,colors",
            includeReplies = null,
        )
        return response.body()
    }

    suspend fun getCommentsCount(): Int? {
        val response = usersApi.getUsersComments(
            id = "me",
            commentType = "all",
            type = "all",
            limit = 1,
            includeReplies = "true",
        )
        return response.response.headers["x-pagination-item-count"]?.toIntOrNull()
    }

    suspend fun postReport(
        userId: TraktId,
        reason: String,
        message: String,
    ) {
        usersApi.postUsersReport(
            id = userId.value.toString(),
            postUsersReportRequest = PostUsersReportRequest(
                reason = PostUsersReportRequest.Reason.entries.first { it.value == reason },
                message = message.ifBlank { null },
            ),
        )
    }
}
