package tv.trakt.trakt.app.core.player.plex

import androidx.lifecycle.ViewModel
import tv.trakt.trakt.app.core.plex.data.PlexTimelineClient
import tv.trakt.trakt.app.core.plex.data.PlexTimelineClient.Snapshot
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.model.MediaType

internal class TvPlexPlayerViewModel(
    private val analytics: Analytics,
    private val timelineClient: PlexTimelineClient,
) : ViewModel() {
    fun logPlaybackStart(mediaType: MediaType) {
        analytics.playback.logPlaybackStart(mediaType = mediaType.name)
    }

    fun logPlaybackStop(mediaType: MediaType) {
        analytics.playback.logPlaybackStop(mediaType = mediaType.name)
    }

    suspend fun reportTimeline(
        ratingKey: String?,
        token: String?,
        snapshot: Snapshot,
    ) {
        timelineClient.report(
            ratingKey = ratingKey,
            token = token,
            snapshot = snapshot,
        )
    }
}
