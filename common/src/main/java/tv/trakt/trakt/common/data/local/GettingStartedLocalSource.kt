package tv.trakt.trakt.common.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import tv.trakt.trakt.common.model.GettingStartedRecord
import tv.trakt.trakt.common.model.TraktId

class GettingStartedLocalSource(
    private val dataStore: DataStore<Preferences>,
) {
    fun observeRecord(userId: TraktId): Flow<GettingStartedRecord?> {
        val key = keyFor(userId)
        return dataStore.data
            .map { decode(it[key]) }
            .distinctUntilChanged()
    }

    suspend fun update(
        userId: TraktId,
        transform: (GettingStartedRecord?) -> GettingStartedRecord?,
    ) {
        val key = keyFor(userId)
        dataStore.edit { preferences ->
            val updated = transform(decode(preferences[key]))
            if (updated == null) {
                preferences.remove(key)
            } else {
                preferences[key] = Json.encodeToString(updated)
            }
        }
    }

    private fun keyFor(userId: TraktId) = stringPreferencesKey("key_getting_started_${userId.value}")

    private fun decode(value: String?): GettingStartedRecord? {
        if (value == null) return null
        return runCatching { Json.decodeFromString<GettingStartedRecord>(value) }.getOrNull()
    }
}
