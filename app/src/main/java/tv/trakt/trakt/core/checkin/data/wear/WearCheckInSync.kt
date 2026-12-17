package tv.trakt.trakt.core.checkin.data.wear

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.checkin.model.CheckInState
import tv.trakt.trakt.core.checkin.model.afterCredits
import tv.trakt.trakt.core.trivia.usecases.GetTriviaUseCase

// A data item holds at most 100 KB, so only the first facts travel to the watch.
private const val TRIVIA_LIMIT = 30

internal class WearCheckInSync(
    private val appContext: Context,
    private val checkInManager: CheckInManager,
    private val sessionManager: SessionManager,
    private val getTriviaUseCase: GetTriviaUseCase,
) {
    private val checkInUri = Uri.Builder()
        .scheme(PutDataRequest.WEAR_URI_SCHEME)
        .path(WearCheckIn.PATH)
        .build()

    suspend fun observe() {
        checkInManager.observe()
            // A fresh process starts idle before it knows about a running check-in,
            // and must not clear the one the watch is showing.
            .dropWhile { it is CheckInState.Idle }
            .distinctUntilChangedBy { it.toWearCheckIn() }
            .collectLatest { state ->
                val checkIn = state.toWearCheckIn()
                push(checkIn)

                if (checkIn == null) {
                    return@collectLatest
                }

                val trivia = getTrivia(state)
                if (trivia.isNotEmpty()) {
                    push(checkIn.copy(trivia = trivia))
                }
            }
    }

    suspend fun clearIfIdle() {
        if (!checkInManager.isActive()) {
            push(null)
        }
    }

    private suspend fun getTrivia(state: CheckInState): List<String> {
        if (sessionManager.getProfile()?.isAnyVip != true) {
            return emptyList()
        }

        return try {
            val trivia = when (state) {
                is CheckInState.ActiveMovie -> {
                    getTriviaUseCase.getTrivia(state.movie.ids.trakt, MediaType.Movie)
                }
                is CheckInState.ActiveEpisode -> {
                    getTriviaUseCase.getTrivia(state.show.ids.trakt, MediaType.Show)
                }
                CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
                    return emptyList()
                }
            }

            trivia.facts
                .filterNot { it.spoiler }
                .take(TRIVIA_LIMIT)
                .map { it.text }
        } catch (error: Exception) {
            error.rethrowCancellation {
                if (error.getHttpCode() != HTTP_ERROR_NOT_FOUND) {
                    Timber.recordError(error)
                }
            }
            emptyList()
        }
    }

    private suspend fun push(checkIn: WearCheckIn?) {
        val dataClient = Wearable.getDataClient(appContext)
        try {
            if (checkIn == null) {
                dataClient.deleteDataItems(checkInUri).await()
                return
            }

            val request = PutDataRequest.create(WearCheckIn.PATH)
                .setData(checkIn.encode())
                .setUrgent()
            dataClient.putDataItem(request).await()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.d(error, "Check-in not synced to the watch")
            }
        }
    }
}

private fun CheckInState.toWearCheckIn(): WearCheckIn? {
    return when (this) {
        is CheckInState.ActiveMovie -> {
            WearCheckIn(
                title = movie.title,
                startedAtMillis = startedAt.toEpochMilli(),
                expiresAtMillis = expiresAt.toEpochMilli(),
                endsAtMillis = endsAt.toEpochMilli(),
                afterCredits = afterCredits,
            )
        }
        is CheckInState.ActiveEpisode -> {
            WearCheckIn(
                title = show.title,
                startedAtMillis = startedAt.toEpochMilli(),
                expiresAtMillis = expiresAt.toEpochMilli(),
                endsAtMillis = endsAt.toEpochMilli(),
                season = episode.season,
                episode = episode.number,
            )
        }
        CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
            null
        }
    }
}
