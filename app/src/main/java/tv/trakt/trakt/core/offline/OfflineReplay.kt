package tv.trakt.trakt.core.offline

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * Marks a coroutine that replays a queued action. Requests made inside it run directly and are
 * never queued again. [isApplied] turns true once the write itself has reached the server.
 */
internal class OfflineReplay : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<OfflineReplay>

    @Volatile
    var isApplied = false
        private set

    fun markApplied() {
        isApplied = true
    }
}
