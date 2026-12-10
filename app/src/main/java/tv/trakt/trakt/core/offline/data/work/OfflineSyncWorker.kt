package tv.trakt.trakt.core.offline.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.core.offline.OfflineReplay
import tv.trakt.trakt.core.offline.OfflineSyncNotifier
import tv.trakt.trakt.core.offline.data.OfflineActionsLocalSource
import tv.trakt.trakt.core.offline.model.OfflineSyncResult
import tv.trakt.trakt.core.offline.model.QueuedOfflineAction
import tv.trakt.trakt.core.offline.usecases.ReplayOfflineActionUseCase
import java.io.IOException
import java.util.concurrent.TimeUnit.SECONDS

private const val WORK_NAME = "offline_sync_work"
private const val BACKOFF_DELAY_SECONDS = 30L
private const val MAX_SERVER_ERROR_RETRIES = 5

private const val OUTCOME_DONE = "done"
private const val OUTCOME_FAILED = "failed"

internal class OfflineSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    private val sessionManager: SessionManager,
    private val localSource: OfflineActionsLocalSource,
    private val replayActionUseCase: ReplayOfflineActionUseCase,
    private val notifier: OfflineSyncNotifier,
    private val analytics: Analytics,
) : CoroutineWorker(appContext, workerParams) {
    companion object {
        fun schedule(appContext: Context) {
            val workRequest = OneTimeWorkRequestBuilder<OfflineSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_DELAY_SECONDS, SECONDS)
                .build()

            // Appending covers an action queued while a run is finishing.
            WorkManager
                .getInstance(appContext)
                .enqueueUniqueWork(
                    WORK_NAME,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    workRequest,
                )
        }
    }

    override suspend fun doWork(): Result {
        if (!sessionManager.isAuthenticated()) {
            Timber.d("Not authenticated, dropping offline actions")
            localSource.clear()
            return Result.failure()
        }

        return withContext(Dispatchers.IO) {
            var synced = 0
            var failed = 0
            try {
                while (true) {
                    val queued = localSource.first() ?: break
                    when (replay(queued)) {
                        ReplayOutcome.Done -> {
                            synced++
                        }
                        ReplayOutcome.Rejected -> {
                            failed++
                        }
                        ReplayOutcome.Interrupted -> {
                            return@withContext Result.retry()
                        }
                    }
                }
                Result.success()
            } finally {
                // A stopped worker has already dropped the rejected actions, so it still reports them.
                withContext(NonCancellable) {
                    report(synced, failed)
                }
            }
        }
    }

    private suspend fun replay(queued: QueuedOfflineAction): ReplayOutcome {
        val replay = OfflineReplay()
        try {
            replayActionUseCase.replay(queued.action, replay)
        } catch (error: Exception) {
            if (!replay.isApplied) {
                error.rethrowCancellation()
                return onReplayFailed(queued, error)
            }
            // The write reached the server and only a later refresh failed. Another run would repeat it.
            complete(queued, OUTCOME_DONE)
            error.rethrowCancellation()
            Timber.d(error, "Offline action applied, refresh failed")
            return ReplayOutcome.Done
        }

        complete(queued, OUTCOME_DONE)
        return ReplayOutcome.Done
    }

    private suspend fun onReplayFailed(
        queued: QueuedOfflineAction,
        error: Exception,
    ): ReplayOutcome {
        if (error is IOException) {
            Timber.d(error, "Connection lost, offline actions stay queued")
            return ReplayOutcome.Interrupted
        }
        if (error.isTransientServerError() && queued.serverErrors < MAX_SERVER_ERROR_RETRIES) {
            Timber.d(error, "Server unavailable, offline actions stay queued")
            localSource.addServerError(queued.id)
            return ReplayOutcome.Interrupted
        }
        // The server rejected the action, so replaying it again cannot succeed.
        Timber.recordError(error)
        complete(queued, OUTCOME_FAILED)
        return ReplayOutcome.Rejected
    }

    private suspend fun complete(
        queued: QueuedOfflineAction,
        outcome: String,
    ) {
        // A stop request must not leave an already sent action in the queue.
        withContext(NonCancellable) {
            localSource.remove(queued.id)
        }
        analytics.logOfflineReplayed(type = queued.action.type.value, outcome = outcome)
    }

    private fun Exception.isTransientServerError(): Boolean {
        val code = getHttpCode() ?: return false
        return code == HttpStatusCode.TooManyRequests.value || code >= HttpStatusCode.InternalServerError.value
    }

    private suspend fun report(
        synced: Int,
        failed: Int,
    ) {
        if (synced == 0 && failed == 0) {
            return
        }
        notifier.report(OfflineSyncResult(synced = synced, failed = failed))
    }

    private enum class ReplayOutcome {
        Done,
        Rejected,
        Interrupted,
    }
}
