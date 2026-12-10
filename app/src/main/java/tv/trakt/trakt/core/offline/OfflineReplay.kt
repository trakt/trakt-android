package tv.trakt.trakt.core.offline

import kotlin.coroutines.CoroutineContext

/**
 * Marks a coroutine that replays a queued action. Requests made inside it run directly and are
 * never queued again.
 */
internal data object OfflineReplay : CoroutineContext.Element, CoroutineContext.Key<OfflineReplay> {
    override val key: CoroutineContext.Key<*> get() = this
}
