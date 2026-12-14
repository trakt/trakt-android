package tv.trakt.trakt.common.data.local

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.calendar.CalendarItem
import java.time.Instant

class HomeUpcomingLocalSource {
    private val mutex = Mutex()

    private val storage = mutableMapOf<TraktId, CalendarItem>()
    private val unfilteredStorage = mutableMapOf<TraktId, CalendarItem>()
    private var unfilteredFetchedAt: Instant? = null
    private val updatedAt = MutableSharedFlow<Instant?>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    suspend fun setItems(
        items: List<CalendarItem>,
        filtered: Boolean,
    ) {
        mutex.withLock {
            storage.replaceWith(items)
            if (filtered) {
                // A filtered load cannot refresh the unfiltered copy, so it is marked for a refetch.
                unfilteredFetchedAt = null
            } else {
                unfilteredStorage.replaceWith(items)
                unfilteredFetchedAt = nowUtcInstant()
            }
        }
    }

    suspend fun setUnfilteredItems(items: List<CalendarItem>) {
        mutex.withLock {
            unfilteredStorage.replaceWith(items)
            unfilteredFetchedAt = nowUtcInstant()
        }
    }

    suspend fun getItems(): List<CalendarItem> {
        return mutex.withLock {
            storage.values.toList()
        }
    }

    suspend fun getUnfilteredItems(): List<CalendarItem> {
        return mutex.withLock {
            unfilteredStorage.values.toList()
        }
    }

    suspend fun getUnfilteredFetchedAt(): Instant? {
        return mutex.withLock {
            unfilteredFetchedAt
        }
    }

    suspend fun removeShowItems(
        showIds: List<TraktId>,
        notify: Boolean,
    ) {
        mutex.withLock {
            storage.removeShows(showIds)
            unfilteredStorage.removeShows(showIds)

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    fun observeUpdates(): Flow<Instant?> {
        return updatedAt.asSharedFlow()
    }

    fun clear() {
        storage.clear()
        unfilteredStorage.clear()
        unfilteredFetchedAt = null
        updatedAt.tryEmit(null)
    }

    private fun MutableMap<TraktId, CalendarItem>.replaceWith(items: List<CalendarItem>) {
        clear()
        putAll(items.associateBy { it.id })
    }

    private fun MutableMap<TraktId, CalendarItem>.removeShows(showIds: List<TraktId>) {
        values.removeAll { it is CalendarItem.EpisodeItem && it.show.ids.trakt in showIds }
    }
}
