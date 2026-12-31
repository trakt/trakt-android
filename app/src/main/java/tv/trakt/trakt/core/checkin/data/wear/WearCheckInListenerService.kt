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
                    wearCheckInSync.clearIfIdle()
                }
            }
            WearCheckIn.PATH_REFRESH -> {
                scope.launch {
                    if (checkInManager.checkActive()) {
                        wearCheckInSync.clearIfIdle()
                    }
                }
            }
        }
    }

    override fun onRequest(
        nodeId: String,
        path: String,
        request: ByteArray,
    ): Task<ByteArray>? {
        val handler: suspend () -> ByteArray = when (path) {
            WearCheckIn.PATH_RATE -> {
                val rating = request.firstOrNull()?.toInt() ?: return null
                suspend { WearCheckIn.encodeReply(wearCheckInActions.rate(rating)) }
            }
            WearCheckIn.PATH_FAVORITE -> {
                val favorite = request.firstOrNull() ?: return null
                suspend { WearCheckIn.encodeReply(wearCheckInActions.setFavorite(favorite != 0.toByte())) }
            }
            WearCheckIn.PATH_REACTIONS -> {
                suspend {
                    val reactions = wearCheckInActions.setReactions(WearCheckIn.decodeReactions(request))
                    WearCheckIn.encodeReactionsReply(reactions)
                }
            }
            else -> {
                return super.onRequest(nodeId, path, request)
            }
        }

        Timber.d("Watch request received: %s", path)

        // The watch keeps a change only when this reply confirms it.
        return ProcessLifecycleOwner.get().lifecycleScope
            .async { handler() }
            .asTask()
    }
}
