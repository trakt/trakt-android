package tv.trakt.trakt.core.home.sections.recommended.usecase

import tv.trakt.trakt.common.data.remote.MediaRemoteSource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendationReasonsResponse

internal class GetRecommendationReasonsUseCase(
    private val remoteSource: MediaRemoteSource,
) {
    suspend fun getReasons(
        type: MediaType,
        mediaId: TraktId,
    ): V3RecommendationReasonsResponse {
        return remoteSource.getRecommendationReasons(
            type = type,
            mediaId = mediaId,
        )
    }
}
