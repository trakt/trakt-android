package tv.trakt.trakt.common.data.remote

import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.networking.api.v3.V3MediaInsightsApi
import tv.trakt.trakt.common.networking.api.v3.model.V3SeasonRecapResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3ShowRecapStoryResponse

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403

class RecapRemoteSource(
    private val v3MediaInsightsApi: V3MediaInsightsApi,
) {
    suspend fun getSeasonRecap(
        showId: TraktId,
        season: Int,
    ): V3SeasonRecapResponse? {
        return try {
            v3MediaInsightsApi.getSeasonRecap(showId, season)
        } catch (error: Exception) {
            if (error.getHttpCode() in UnavailableCodes) {
                return null
            }
            throw error
        }
    }

    suspend fun getShowRecapStory(
        showId: TraktId,
        through: Int,
    ): V3ShowRecapStoryResponse? {
        return try {
            v3MediaInsightsApi.getShowRecapStory(showId, through)
        } catch (error: Exception) {
            if (error.getHttpCode() in UnavailableCodes) {
                return null
            }
            throw error
        }
    }

    private companion object {
        val UnavailableCodes = setOf(HTTP_UNAUTHORIZED, HTTP_FORBIDDEN, HTTP_ERROR_NOT_FOUND)
    }
}
