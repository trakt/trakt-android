package tv.trakt.trakt.core.checkin.data.wear

import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import timber.log.Timber
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.core.checkin.data.CheckInManager

internal class WearCheckInListenerService : WearableListenerService() {
    private val checkInManager: CheckInManager by inject()
    private val wearCheckInSync: WearCheckInSync by inject()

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
        }
    }
}
