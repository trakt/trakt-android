package tv.trakt.trakt.core.notifications.usecases

import android.content.Context
import tv.trakt.trakt.core.notifications.data.work.ScheduleNotificationsWorker
import tv.trakt.trakt.core.notifications.data.work.mir.ScheduleMonthReviewNotificationWorker
import tv.trakt.trakt.core.notifications.push.data.work.SyncPushTokenWorker

internal class ScheduleNotificationsUseCase(
    private val appContext: Context,
) {
    fun schedule(forceRemote: Boolean = false) {
        ScheduleNotificationsWorker.schedule(
            appContext = appContext,
            forceRemote = forceRemote,
        )
    }

    fun clear() {
        ScheduleNotificationsWorker.clear(appContext)
    }

    fun scheduleMonthReview() {
        ScheduleMonthReviewNotificationWorker.schedule(appContext)
    }

    fun clearMonthReview() {
        ScheduleMonthReviewNotificationWorker.clear(appContext)
    }

    fun syncPushToken() {
        SyncPushTokenWorker.schedule(appContext)
    }
}
