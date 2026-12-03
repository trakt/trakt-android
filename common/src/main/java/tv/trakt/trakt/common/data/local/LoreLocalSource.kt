package tv.trakt.trakt.common.data.local

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.MediaLore

class LoreLocalSource {
    private val mutex = Mutex()
    private val storage = mutableMapOf<Key, MediaLore>()

    suspend fun getLore(key: Key): MediaLore? {
        return mutex.withLock {
            storage[key]
        }
    }

    suspend fun upsertLore(
        key: Key,
        lore: MediaLore,
    ) {
        mutex.withLock {
            storage[key] = lore
        }
    }

    // Lore can differ for VIP users, so each tier is cached separately.
    data class Key(
        val type: MediaType,
        val id: TraktId,
        val isVip: Boolean,
    )
}
