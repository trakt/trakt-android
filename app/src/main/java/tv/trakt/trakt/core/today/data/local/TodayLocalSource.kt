package tv.trakt.trakt.core.today.data.local

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import java.time.ZonedDateTime

/** One day of the Today page, tagged with the page load time it was fetched for. */
internal data class TodayOverviewSnapshot(
    val loadedAt: ZonedDateTime,
    val activities: List<FollowingActivity>,
    val forYou: List<TodayForYouItem>,
)

/** In-memory only, cleared on logout. */
internal class TodayLocalSource {
    private val mutex = Mutex()
    private var storage: List<FollowingActivity> = emptyList()
    private var forYouStorage: List<TodayForYouItem> = emptyList()
    private var overviewStorage: Map<TodayDayKind, TodayOverviewSnapshot> = emptyMap()

    // Watched items stay hidden until the next fetch, which no longer returns them.
    private var watchedForYouKeys: Set<String> = emptySet()

    suspend fun setActivities(activities: List<FollowingActivity>) {
        mutex.withLock {
            storage = activities
        }
    }

    suspend fun getActivities(): List<FollowingActivity> {
        return mutex.withLock {
            storage
        }
    }

    suspend fun setForYou(items: List<TodayForYouItem>) {
        mutex.withLock {
            forYouStorage = items
            watchedForYouKeys = emptySet()
        }
    }

    suspend fun getForYou(): List<TodayForYouItem> {
        return mutex.withLock {
            forYouStorage.filterNot { it.key in watchedForYouKeys }
        }
    }

    suspend fun setForYouWatched(
        key: String,
        watched: Boolean,
    ) {
        mutex.withLock {
            watchedForYouKeys = when {
                watched -> watchedForYouKeys + key
                else -> watchedForYouKeys - key
            }
        }
    }

    suspend fun setOverview(
        day: TodayDayKind,
        snapshot: TodayOverviewSnapshot,
    ) {
        mutex.withLock {
            overviewStorage = overviewStorage + (day to snapshot)
        }
    }

    suspend fun getOverview(day: TodayDayKind): TodayOverviewSnapshot? {
        return mutex.withLock {
            overviewStorage[day]
        }
    }

    suspend fun retainOverview(day: TodayDayKind) {
        mutex.withLock {
            overviewStorage = overviewStorage.filterKeys { it == day }
        }
    }

    fun clear() {
        storage = emptyList()
        forYouStorage = emptyList()
        overviewStorage = emptyMap()
        watchedForYouKeys = emptySet()
    }
}
