package tv.trakt.trakt.core.checkin.data.wear

import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import timber.log.Timber
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.checkin.model.CheckInState
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase

private const val RATING_SOURCE = "wear"

internal class WearCheckInListenerService : WearableListenerService() {
    private val checkInManager: CheckInManager by inject()
    private val wearCheckInSync: WearCheckInSync by inject()
    private val scheduleRatingUseCase: ScheduleRatingUseCase by inject()

    override fun onMessageReceived(event: MessageEvent) {
        Timber.d("Watch message received: %s", event.path)

        // The service is destroyed as soon as this returns, so the work runs in the process scope.
        val scope = ProcessLifecycleOwner.get().lifecycleScope
        when (event.path) {
            WearCheckIn.PATH_STOP -> {
                scope.launch {
                    checkInManager.stop()
                }
            }
            WearCheckIn.PATH_REFRESH -> {
                scope.launch {
                    checkInManager.checkActive()
                    wearCheckInSync.clearIfIdle()
                }
            }
            WearCheckIn.PATH_RATE -> {
                val rating = event.data.firstOrNull()?.toInt() ?: return
                scope.launch {
                    rate(rating)
                }
            }
        }
    }

    private suspend fun rate(rating: Int) {
        // A rating of 0 removes the rating.
        if (rating !in 0..WearCheckIn.RATING_MAX) {
            Timber.w("Invalid rating from the watch: %s", rating)
            return
        }

        when (val state = checkInManager.observe().first()) {
            is CheckInState.ActiveMovie -> {
                scheduleRatingUseCase.schedule(
                    mediaId = state.movie.ids.trakt,
                    mediaType = MediaType.Movie,
                    rating = rating,
                    source = RATING_SOURCE,
                )
            }
            is CheckInState.ActiveEpisode -> {
                scheduleRatingUseCase.schedule(
                    mediaId = state.episode.ids.trakt,
                    mediaType = MediaType.Episode,
                    rating = rating,
                    source = RATING_SOURCE,
                )
            }
            CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
                Timber.d("No active check-in to rate")
            }
        }
    }
}
