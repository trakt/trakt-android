package tv.trakt.trakt.common.data.local

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

private val CACHE_MAX_AGE = 5.minutes

/**
 * Remembers what each Discover rail last fetched and when, so a rail can skip a remote load while
 * its cached items are recent. In memory only: the first load after a process start always fetches.
 */
class DiscoverFreshnessLocalSource {
    private val mutex = Mutex()
    private val fetched = mutableMapOf<String, Pair<DiscoverRequest, Instant>>()

    suspend fun isFresh(
        request: DiscoverRequest,
        now: Instant,
    ): Boolean {
        // Rails that hide watched or watchlisted titles change with the user's own actions.
        if (request.filter.hideWatched || request.filter.hideWatchlist) {
            return false
        }

        return mutex.withLock {
            val (lastRequest, fetchedAt) = fetched[request.rail] ?: return@withLock false
            lastRequest == request && now < fetchedAt.plus(CACHE_MAX_AGE.toJavaDuration())
        }
    }

    suspend fun markFetched(
        request: DiscoverRequest,
        now: Instant,
    ) {
        mutex.withLock {
            fetched[request.rail] = request to now
        }
    }
}

data class DiscoverRequest(
    val rail: String,
    val filter: GlobalFilter,
    val variant: String? = null,
)
