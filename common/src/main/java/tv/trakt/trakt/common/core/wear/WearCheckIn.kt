package tv.trakt.trakt.common.core.wear

import androidx.compose.runtime.Immutable
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf

/**
 * Active check-in shared between the phone and the watch through the Wearable Data Layer.
 */
@Immutable
@Serializable
data class WearCheckIn(
    val title: String,
    val startedAtMillis: Long,
    val expiresAtMillis: Long,
    val endsAtMillis: Long,
    val season: Int? = null,
    val episode: Int? = null,
    val afterCredits: Int = 0,
    val trivia: List<String> = emptyList(),
    val rating: Int = 0,
    val fanartUrl: String? = null,
) {
    @OptIn(ExperimentalSerializationApi::class)
    fun encode(): ByteArray = ProtoBuf.encodeToByteArray(this)

    companion object {
        const val PATH = "/checkin"
        const val PATH_STOP = "/checkin/stop"
        const val PATH_REFRESH = "/checkin/refresh"
        const val PATH_RATE = "/checkin/rate"

        const val RATING_MAX = 10

        // The phone and the watch update separately, so a payload from another version may not decode.
        @OptIn(ExperimentalSerializationApi::class)
        fun decode(bytes: ByteArray): WearCheckIn? {
            return try {
                ProtoBuf.decodeFromByteArray<WearCheckIn>(bytes)
            } catch (_: SerializationException) {
                null
            }
        }
    }
}
