package tv.trakt.trakt.wear.core.checkin.data

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import kotlin.time.Duration.Companion.seconds

private val REPLY_TIMEOUT = 10.seconds

internal class WearCheckInRepository(
    context: Context,
) {
    private val dataClient = Wearable.getDataClient(context)
    private val messageClient = Wearable.getMessageClient(context)
    private val nodeClient = Wearable.getNodeClient(context)

    private val checkInUri = Uri.Builder()
        .scheme(PutDataRequest.WEAR_URI_SCHEME)
        .path(WearCheckIn.PATH)
        .build()

    fun observe(): Flow<WearCheckIn?> {
        return callbackFlow {
            val listener = DataClient.OnDataChangedListener { events ->
                events
                    .filter { it.dataItem.uri.path == WearCheckIn.PATH }
                    .forEach { trySend(it.toCheckIn()) }
            }

            dataClient.addListener(listener).await()
            trySend(getCheckIn())

            awaitClose { dataClient.removeListener(listener) }
        }.catch { error ->
            Timber.w(error, "Check-in sync with the phone is not available")
            emit(null)
        }
    }

    suspend fun requestRefresh() {
        send(WearCheckIn.PATH_REFRESH)
    }

    suspend fun requestStop() {
        send(WearCheckIn.PATH_STOP)
    }

    /** Returns whether the phone accepted the rating. */
    suspend fun requestRate(rating: Int): Boolean {
        val reply = request(WearCheckIn.PATH_RATE, byteArrayOf(rating.toByte()))
        return reply != null && WearCheckIn.decodeReply(reply)
    }

    /** Returns whether the phone accepted the change. */
    suspend fun requestFavorite(favorite: Boolean): Boolean {
        val reply = request(WearCheckIn.PATH_FAVORITE, byteArrayOf(if (favorite) 1 else 0))
        return reply != null && WearCheckIn.decodeReply(reply)
    }

    /** Returns the reactions the phone holds after the change, or null when it was not applied. */
    suspend fun requestReactions(reactions: List<String>): List<String>? {
        return request(WearCheckIn.PATH_REACTIONS, WearCheckIn.encodeReactions(reactions))
            ?.let(WearCheckIn::decodeReactionsReply)
    }

    /** Returns the check-in as the phone last sent it, without changes it has not confirmed. */
    suspend fun getSyncedCheckIn(): WearCheckIn? {
        return try {
            getCheckIn()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.w(error, "Synced check-in is not available")
            }
            null
        }
    }

    private suspend fun getCheckIn(): WearCheckIn? {
        val items = dataClient.getDataItems(checkInUri).await()
        try {
            return items.firstOrNull()?.data?.let(WearCheckIn::decode)
        } finally {
            items.release()
        }
    }

    private suspend fun request(
        path: String,
        data: ByteArray,
    ): ByteArray? {
        return try {
            val node = nodeClient.connectedNodes.await().firstOrNull() ?: return null
            withTimeoutOrNull(REPLY_TIMEOUT) {
                messageClient.sendRequest(node.id, path, data).await()
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.w(error, "Request not confirmed by the phone: %s", path)
            }
            null
        }
    }

    private suspend fun send(path: String) {
        try {
            nodeClient.connectedNodes.await().forEach { node ->
                messageClient.sendMessage(node.id, path, null).await()
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.w(error, "Message not sent to the phone: %s", path)
            }
        }
    }
}

private fun DataEvent.toCheckIn(): WearCheckIn? {
    if (type == DataEvent.TYPE_DELETED) {
        return null
    }
    return dataItem.data?.let(WearCheckIn::decode)
}
