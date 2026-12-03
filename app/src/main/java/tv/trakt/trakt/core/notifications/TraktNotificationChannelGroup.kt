package tv.trakt.trakt.core.notifications

import android.app.NotificationChannelGroup

enum class TraktNotificationChannelGroup(
    val id: String,
    val title: String,
) {
    Media(
        id = "id_channel_group_media",
        title = "Media",
    ),
    CheckIn(
        id = "id_channel_group_checkin",
        title = "Now Watching (Check In)",
    ),
    Recap(
        id = "id_channel_group_recap",
        title = "Recap",
    ),
    Social(
        id = "id_channel_group_social",
        title = "Social",
    ),
    ;

    fun createChannelGroup(): NotificationChannelGroup {
        return NotificationChannelGroup(
            id,
            title,
        )
    }
}
