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
    val canFavorite: Boolean = false,
    val favorite: Boolean = false,
    val canReact: Boolean = false,
    val reactions: List<String> = emptyList(),
) {
    @OptIn(ExperimentalSerializationApi::class)
    fun encode(): ByteArray = ProtoBuf.encodeToByteArray(this)

    companion object {
        // Matches the name in android_wear_capabilities of the watch app.
        const val CAPABILITY = "trakt_check_in"

        const val PATH = "/checkin"
        const val PATH_STOP = "/checkin/stop"
        const val PATH_REFRESH = "/checkin/refresh"
        const val PATH_RATE = "/checkin/rate"
        const val PATH_FAVORITE = "/checkin/favorite"
        const val PATH_REACTIONS = "/checkin/reactions"

        const val RATING_MAX = 10

        private const val REACTIONS_SEPARATOR = ","

        private const val REPLY_APPLIED: Byte = 1

        fun encodeReply(applied: Boolean): ByteArray {
            return if (applied) byteArrayOf(REPLY_APPLIED) else byteArrayOf()
        }

        fun decodeReply(bytes: ByteArray): Boolean = bytes.firstOrNull() == REPLY_APPLIED

        /** The whole picked set travels in one request, so a repeated request cannot skew it. */
        fun encodeReactions(reactions: List<String>): ByteArray {
            return reactions.joinToString(REACTIONS_SEPARATOR).encodeToByteArray()
        }

        fun decodeReactions(bytes: ByteArray): List<String> {
            return bytes.decodeToString()
                .split(REACTIONS_SEPARATOR)
                .filter { it.isNotBlank() }
        }

        /** Carries the reactions held after the change. A null [reactions] means it was not applied. */
        fun encodeReactionsReply(reactions: List<String>?): ByteArray {
            return when (reactions) {
                null -> byteArrayOf()
                else -> byteArrayOf(REPLY_APPLIED) + encodeReactions(reactions)
            }
        }

        fun decodeReactionsReply(bytes: ByteArray): List<String>? {
            if (bytes.firstOrNull() != REPLY_APPLIED) {
                return null
            }
            return decodeReactions(bytes.copyOfRange(1, bytes.size))
        }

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
