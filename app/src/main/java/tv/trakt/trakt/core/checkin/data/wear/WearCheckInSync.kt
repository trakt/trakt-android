package tv.trakt.trakt.core.checkin.data.wear

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.checkin.model.CheckInState

internal class WearCheckInSync(
    private val appContext: Context,
    private val checkInManager: CheckInManager,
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
            .map { it.toWearCheckIn() }
            .distinctUntilChanged()
            .collect { push(it) }
    }

    suspend fun syncNow() {
        push(checkInManager.observe().first().toWearCheckIn())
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
