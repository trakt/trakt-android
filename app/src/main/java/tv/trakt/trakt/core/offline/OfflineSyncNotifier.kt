package tv.trakt.trakt.core.offline

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tv.trakt.trakt.common.ui.theme.colors.Purple500
import tv.trakt.trakt.core.notifications.TraktNotificationChannel
import tv.trakt.trakt.core.notifications.usecases.EnableNotificationsUseCase
import tv.trakt.trakt.core.offline.data.OfflineActionsLocalSource
import tv.trakt.trakt.core.offline.model.OfflineSyncResult
import tv.trakt.trakt.resources.R

private const val NOTIFICATION_ID = 534_001

/**
 * Reports the result of an offline sync. In the foreground the result is exposed for a snackbar.
 * In the background only failures are reported: with a system notification when allowed,
 * otherwise they are kept and shown on the next app open.
 */
internal class OfflineSyncNotifier(
    private val appContext: Context,
    private val localSource: OfflineActionsLocalSource,
    private val enableNotificationsUseCase: EnableNotificationsUseCase,
) {
    private val resultState = MutableStateFlow<OfflineSyncResult?>(null)
    val result: StateFlow<OfflineSyncResult?> = resultState.asStateFlow()

    suspend fun report(result: OfflineSyncResult) {
        if (isAppInForeground()) {
            addPending(result)
            return
        }
        if (result.failed == 0) {
            return
        }
        if (!postFailureNotification(result.failed)) {
            localSource.addUnreportedFailures(result.failed)
        }
    }

    suspend fun restoreUnreportedFailures() {
        val failed = localSource.takeUnreportedFailures()
        if (failed > 0) {
            addPending(OfflineSyncResult(synced = 0, failed = failed))
        }
    }

    /** Clears [shown] unless a newer report was added to it in the meantime. */
    fun consumeResult(shown: OfflineSyncResult) {
        resultState.compareAndSet(shown, null)
    }

    private fun addPending(result: OfflineSyncResult) {
        resultState.update { pending ->
            OfflineSyncResult(
                synced = (pending?.synced ?: 0) + result.synced,
                failed = (pending?.failed ?: 0) + result.failed,
            )
        }
    }

    private fun isAppInForeground(): Boolean {
        return ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    }

    private suspend fun postFailureNotification(failed: Int): Boolean {
        if (!canPostNotifications()) {
            return false
        }

        val content = OfflineSyncResult(synced = 0, failed = failed).toMessage(appContext.resources)
        val notification = Notification
            .Builder(appContext, TraktNotificationChannel.OfflineSync.id)
            .setContentIntent(createLaunchIntent())
            .setSmallIcon(R.drawable.ic_trakt_icon_notification)
            .setContentTitle(appContext.getString(R.string.text_offline_sync_failed_title))
            .setContentText(content)
            .setStyle(Notification.BigTextStyle().bigText(content))
            .setAutoCancel(true)
            .setColor(Purple500.toArgb())
            .build()

        NotificationManagerCompat
            .from(appContext)
            .notify(NOTIFICATION_ID, notification)
        return true
    }

    private suspend fun canPostNotifications(): Boolean {
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, POST_NOTIFICATIONS) == PERMISSION_GRANTED
        return hasPermission && isChannelEnabled() && enableNotificationsUseCase.isNotificationsEnabled()
    }

    private fun isChannelEnabled(): Boolean {
        val manager = NotificationManagerCompat.from(appContext)
        val channel = manager.getNotificationChannel(TraktNotificationChannel.OfflineSync.id)
        return manager.areNotificationsEnabled() &&
            channel != null &&
            channel.importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    private fun createLaunchIntent(): PendingIntent? {
        val intent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
            ?: return null
        return PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
