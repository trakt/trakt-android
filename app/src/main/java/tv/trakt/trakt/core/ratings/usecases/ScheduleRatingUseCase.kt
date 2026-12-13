package tv.trakt.trakt.core.ratings.usecases

import android.content.Context
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.ratings.data.work.PostRatingWorker

internal class ScheduleRatingUseCase(
    private val appContext: Context,
) {
    fun schedule(
        mediaId: TraktId,
        mediaType: MediaType,
        rating: Int,
        source: String? = null,
        origin: ChangeOrigin? = null,
    ) {
        PostRatingWorker.scheduleOneTime(
            appContext = appContext,
            mediaId = mediaId,
            mediaType = mediaType,
            rating = rating,
            source = source,
            origin = origin,
        )
    }
}
