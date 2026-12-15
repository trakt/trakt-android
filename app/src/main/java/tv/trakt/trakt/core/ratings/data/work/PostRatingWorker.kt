package tv.trakt.trakt.core.ratings.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.ratings.usecases.DeleteRatingUseCase
import tv.trakt.trakt.common.core.ratings.usecases.PostRatingUseCase
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.errors.GlobalErrorsManager
import tv.trakt.trakt.common.helpers.extensions.isOnline
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.offline.OfflineActionsExecutor
import tv.trakt.trakt.core.offline.model.OfflineAction
import tv.trakt.trakt.core.ratings.rateprompt.RatePromptManager
import java.io.IOException
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.toJavaDuration

private const val MAX_RETRY_ATTEMPTS = 2

internal class PostRatingWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    val sessionManager: SessionManager,
    val postRatingUseCase: PostRatingUseCase,
    val deleteRatingUseCase: DeleteRatingUseCase,
    val loadUserRatingUseCase: LoadUserRatingsUseCase,
    val dataChanges: DataChanges,
    val ratePromptManager: RatePromptManager,
    val offlineActions: OfflineActionsExecutor,
    val errorsManager: GlobalErrorsManager,
    val analytics: Analytics,
) : CoroutineWorker(appContext, workerParams) {
    companion object {
        fun scheduleOneTime(
            appContext: Context,
            mediaId: TraktId,
            mediaType: MediaType,
            rating: Int,
            source: String? = null,
            origin: ChangeOrigin? = null,
        ) {
            val workRequest = OneTimeWorkRequestBuilder<PostRatingWorker>()
                .setInputData(
                    Data.Builder()
                        .putInt("mediaId", mediaId.value)
                        .putString("mediaType", mediaType.name)
                        .putInt("rating", rating)
                        .putString("source", source)
                        .putString("origin", origin?.key)
                        .build(),
                )
                .setInitialDelay(300.milliseconds.toJavaDuration())
                .setBackoffCriteria(BackoffPolicy.LINEAR, 3, SECONDS)
                .build()

            WorkManager
                .getInstance(appContext)
                .enqueueUniqueWork(
                    "post_rating_${mediaId.value}_${mediaType.value}",
                    ExistingWorkPolicy.REPLACE,
                    workRequest,
                )
        }
    }

    override suspend fun doWork(): Result {
        if (!sessionManager.isAuthenticated()) {
            Timber.d("Not authenticated, cannot post rating")
            return Result.failure()
        }

        val mediaId = inputData.getInt("mediaId", -1)
        val mediaType = MediaType.entries.find { it.name == inputData.getString("mediaType") }
        val ratingValue = inputData.getInt("rating", -1)
        val source = inputData.getString("source")
        val origin = inputData.getString("origin")?.let(::ChangeOrigin)

        if (mediaId == -1) {
            Timber.d("Invalid media ID, cannot post rating")
            return Result.failure()
        }

        if (mediaType == null) {
            Timber.d("Invalid media type, cannot post rating")
            return Result.failure()
        }

        if (ratingValue == -1) {
            Timber.d("No rating value provided, cannot post rating")
            return Result.failure()
        }

        if (!applicationContext.isOnline()) {
            Timber.d("No connection, queueing rating")
            return queuePosting(mediaId.toTraktId(), mediaType, ratingValue)
        }

        try {
            withContext(Dispatchers.IO) {
                postRating(
                    mediaId = mediaId.toTraktId(),
                    mediaType = mediaType,
                    rating = ratingValue,
                    source = source,
                )
            }
        } catch (error: Exception) {
            if (error is CancellationException) {
                return Result.failure()
            }
            if (error is IOException) {
                Timber.d(error, "Request failed without a response, queueing rating")
                return queuePosting(mediaId.toTraktId(), mediaType, ratingValue)
            }
            Timber.recordError(error)

            if (runAttemptCount + 1 < MAX_RETRY_ATTEMPTS) {
                return Result.retry()
            }

            Timber.d("Max retry attempts reached, failing work")
            return failPosting(error)
        }

        offlineActions.supersede(
            OfflineAction.PostRating(
                mediaType = mediaType,
                mediaId = mediaId.toTraktId(),
                rating = ratingValue,
            ),
        )

        if (ratingValue > 0 && origin != ChangeOrigin.RatePrompt) {
            ratePromptManager.onMediaRated(
                mediaId = mediaId.toTraktId(),
                mediaType = mediaType,
            )
        }

        try {
            withContext(Dispatchers.IO) {
                delay(200.milliseconds)
                when (mediaType) {
                    MediaType.Show -> loadUserRatingUseCase.loadShows()
                    MediaType.Movie -> loadUserRatingUseCase.loadMovies()
                    MediaType.Episode -> loadUserRatingUseCase.loadEpisodes()
                    MediaType.Season -> loadUserRatingUseCase.loadSeasons()
                }
            }
            dataChanges.notify(Kind.Ratings, origin = origin)
        } catch (error: Exception) {
            if (error is CancellationException) {
                return Result.failure()
            }
            // The rating is posted, so screens keep their optimistic state instead of a stale refresh.
            Timber.recordError(error)
        }

        Timber.d("Successfully posted rating.")
        return Result.success()
    }

    private fun failPosting(error: Exception): Result {
        // The local ratings were never updated, so a refresh reverts optimistic UI updates.
        dataChanges.notify(Kind.Ratings)
        errorsManager.tryEmit(PostRatingException(error))
        return Result.failure()
    }

    private suspend fun queuePosting(
        mediaId: TraktId,
        mediaType: MediaType,
        rating: Int,
    ): Result {
        offlineActions.enqueue(
            OfflineAction.PostRating(
                mediaType = mediaType,
                mediaId = mediaId,
                rating = rating,
            ),
        )
        // The local ratings were never updated, so a refresh reverts optimistic UI updates.
        dataChanges.notify(Kind.Ratings)
        return Result.failure()
    }

    private suspend fun postRating(
        mediaId: TraktId,
        mediaType: MediaType,
        rating: Int,
        source: String?,
    ) {
        if (rating <= 0) {
            deleteRatingUseCase.deleteRating(
                mediaId = mediaId,
                mediaType = mediaType,
            )
            analytics.ratings.logRatingRemove(
                mediaType = mediaType.value,
                source = source,
            )
            return
        }

        val isChange = hasLocalRating(mediaId, mediaType)
        postRatingUseCase.postRating(
            mediaId = mediaId,
            mediaType = mediaType,
            rating = rating,
        )

        if (isChange) {
            analytics.ratings.logRatingChange(
                rating = rating,
                mediaType = mediaType.value,
                source = source,
            )
        } else {
            analytics.ratings.logRatingAdd(
                rating = rating,
                mediaType = mediaType.value,
                source = source,
            )
        }
    }

    // Local ratings refresh only after a post, so they still hold the previous value here.
    private suspend fun hasLocalRating(
        mediaId: TraktId,
        mediaType: MediaType,
    ): Boolean {
        val ratings = when (mediaType) {
            MediaType.Show -> loadUserRatingUseCase.loadLocalShows()
            MediaType.Movie -> loadUserRatingUseCase.loadLocalMovies()
            MediaType.Episode -> loadUserRatingUseCase.loadLocalEpisodes()
            MediaType.Season -> loadUserRatingUseCase.loadLocalSeasons()
        }
        return ratings.containsKey(mediaId)
    }
}
