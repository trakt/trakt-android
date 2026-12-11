package tv.trakt.trakt.core.offline

import android.content.Context
import kotlinx.coroutines.currentCoroutineContext
import timber.log.Timber
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.errors.GlobalErrorsManager
import tv.trakt.trakt.common.helpers.extensions.isOnline
import tv.trakt.trakt.core.offline.data.OfflineActionsLocalSource
import tv.trakt.trakt.core.offline.data.work.OfflineSyncWorker
import tv.trakt.trakt.core.offline.model.OfflineAction
import tv.trakt.trakt.core.offline.model.OfflineQueuedException
import java.io.IOException

internal class OfflineActionsExecutor(
    private val appContext: Context,
    private val localSource: OfflineActionsLocalSource,
    private val analytics: Analytics,
    private val errorsManager: GlobalErrorsManager,
) {
    /**
     * Runs [request]. Without a connection the [action] is saved for a later replay instead and
     * [OfflineQueuedException] is thrown, so the caller skips its own state updates.
     */
    suspend fun <T> execute(
        action: OfflineAction,
        request: suspend () -> T,
    ): T {
        val replay = currentCoroutineContext()[OfflineReplay]
        if (replay != null) {
            return request().also { replay.markApplied() }
        }

        if (!appContext.isOnline()) {
            enqueue(action)
            throw OfflineQueuedException()
        }

        val result = try {
            request()
        } catch (error: IOException) {
            Timber.d(error, "Request failed without a response, queueing")
            enqueue(action)
            throw OfflineQueuedException()
        }
        supersede(action)
        return result
    }

    /**
     * Drops queued actions that [action], already sent, makes stale. Without it a later replay
     * would overwrite the newer change.
     */
    suspend fun supersede(action: OfflineAction) {
        localSource.removeReplacedBy(action)
    }

    suspend fun enqueue(action: OfflineAction) {
        localSource.add(action)
        analytics.logOfflineQueued(type = action.type.value)
        OfflineSyncWorker.schedule(appContext)
        errorsManager.tryEmit(OfflineQueuedException())
    }
}
