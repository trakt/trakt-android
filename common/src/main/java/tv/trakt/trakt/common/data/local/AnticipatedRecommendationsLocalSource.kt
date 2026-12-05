@file:OptIn(ExperimentalSerializationApi::class)

package tv.trakt.trakt.common.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import timber.log.Timber
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.recommended.RecommendedItem

class AnticipatedRecommendationsLocalSource(
    private val dataStore: DataStore<Preferences>,
) {
    private val mutex = Mutex()
    private val cache = mutableMapOf<MediaMode, List<RecommendedItem>>()

    suspend fun setItems(
        mode: MediaMode,
        items: List<RecommendedItem>,
    ) {
        mutex.withLock {
            write(mode, items)
        }
    }

    suspend fun getItems(mode: MediaMode): List<RecommendedItem> {
        return mutex.withLock {
            cache.getOrPut(mode) { read(mode) }
        }
    }

    suspend fun removeItem(
        id: TraktId,
        type: MediaType,
    ) {
        mutex.withLock {
            MediaMode.entries.forEach { mode ->
                val items = cache[mode] ?: read(mode)
                val remaining = items.filterNot { it.id == id && it.type == type }
                if (remaining.size != items.size) {
                    write(mode, remaining)
                }
            }
        }
    }

    suspend fun clear() {
        mutex.withLock {
            cache.clear()
            dataStore.edit { prefs ->
                MediaMode.entries.forEach { prefs.remove(it.storageKey) }
            }
        }
    }

    private suspend fun write(
        mode: MediaMode,
        items: List<RecommendedItem>,
    ) {
        cache[mode] = items
        dataStore.edit {
            it[mode.storageKey] = ProtoBuf.encodeToByteArray(items)
        }
    }

    private suspend fun read(mode: MediaMode): List<RecommendedItem> {
        return try {
            dataStore.data.first()[mode.storageKey]
                ?.let { ProtoBuf.decodeFromByteArray<List<RecommendedItem>>(it) }
                ?: emptyList()
        } catch (exception: SerializationException) {
            dataStore.edit { it.remove(mode.storageKey) }
            Timber.e(exception)
            emptyList()
        }
    }
}

private val MediaMode.storageKey: Preferences.Key<ByteArray>
    get() = byteArrayPreferencesKey("key_recommended_anticipated_${name.lowercase()}")
