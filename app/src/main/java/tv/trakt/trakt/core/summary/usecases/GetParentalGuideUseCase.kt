package tv.trakt.trakt.core.summary.usecases

import tv.trakt.trakt.common.data.remote.ParentalGuideRemoteSource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.parentalguide.ParentalGuide

internal class GetParentalGuideUseCase(
    private val remoteSource: ParentalGuideRemoteSource,
) {
    suspend fun getParentalGuide(
        type: MediaType,
        mediaId: TraktId,
    ): ParentalGuide {
        return remoteSource.getParentalGuide(
            type = type,
            mediaId = mediaId,
        )
    }
}
