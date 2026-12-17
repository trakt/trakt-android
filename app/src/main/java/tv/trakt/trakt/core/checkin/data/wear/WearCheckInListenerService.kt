package tv.trakt.trakt.core.checkin.data.wear

import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.asTask
import org.koin.android.ext.android.inject
import timber.log.Timber
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.core.checkin.data.CheckInManager

internal class WearCheckInListenerService : WearableListenerService() {
    private val checkInManager: CheckInManager by inject()
    private val wearCheckInSync: WearCheckInSync by inject()
    private val wearCheckInActions: WearCheckInActions by inject()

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
                    wearCheckInActions.rate(rating)
                }
            }
            WearCheckIn.PATH_FAVORITE -> {
                val favorite = event.data.firstOrNull() ?: return
                scope.launch {
                    wearCheckInActions.setFavorite(favorite != 0.toByte())
                }
            }
        }
    }

    override fun onRequest(
        nodeId: String,
        path: String,
        request: ByteArray,
    ): Task<ByteArray>? {
        if (path != WearCheckIn.PATH_REACTIONS) {
            return super.onRequest(nodeId, path, request)
        }

        Timber.d("Watch request received: %s", path)

        // The watch waits for this reply before it lets the user pick another reaction.
        return ProcessLifecycleOwner.get().lifecycleScope
            .async {
                val reactions = wearCheckInActions.setReactions(WearCheckIn.decodeReactions(request))
                WearCheckIn.encodeReactionsReply(reactions)
            }
            .asTask()
    }
}
