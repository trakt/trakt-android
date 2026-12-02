package tv.trakt.trakt.common.data.remote

import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.networking.api.v3.V3MediaInsightsApi
import tv.trakt.trakt.common.networking.api.v3.model.V3MediaLoreResponse

class LoreRemoteSource(
    private val v3MediaInsightsApi: V3MediaInsightsApi,
) {
    suspend fun getLore(
        type: MediaType,
        slug: SlugId,
    ): V3MediaLoreResponse? {
        return try {
            v3MediaInsightsApi.getLore(
                type = type,
                slug = slug,
            )
        } catch (error: Exception) {
            // Titles without lore 404 upstream, which means no data rather than a failure.
            if (error.getHttpCode() == HTTP_ERROR_NOT_FOUND) {
                return null
            }
            throw error
        }
    }
}
