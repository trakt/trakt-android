package tv.trakt.trakt.common.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import tv.trakt.trakt.common.model.GettingStartedRecord
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.common.model.TraktId

private val baselineSerializer = MapSerializer(GettingStartedStep.serializer(), Int.serializer())

class GettingStartedLocalSource(
    private val dataStore: DataStore<Preferences>,
) {
    fun observeRecord(userId: TraktId): Flow<GettingStartedRecord?> {
        val key = recordKey(userId)
        return dataStore.data
            .map { decode(it[key], GettingStartedRecord.serializer()) }
            .distinctUntilChanged()
    }

    suspend fun update(
        userId: TraktId,
        transform: (GettingStartedRecord?) -> GettingStartedRecord?,
    ) {
        val key = recordKey(userId)
        dataStore.edit { preferences ->
            val current = decode(preferences[key], GettingStartedRecord.serializer())
            preferences.put(key, transform(current), GettingStartedRecord.serializer())
        }
    }

    suspend fun getBaseline(userId: TraktId): Map<GettingStartedStep, Int> {
        return decode(dataStore.data.first()[baselineKey(userId)], baselineSerializer) ?: emptyMap()
    }

    suspend fun setBaseline(
        userId: TraktId,
        baseline: Map<GettingStartedStep, Int>,
    ) {
        dataStore.edit { it.put(baselineKey(userId), baseline, baselineSerializer) }
    }

    private fun recordKey(userId: TraktId) = stringPreferencesKey("key_getting_started_${userId.value}")

    private fun baselineKey(userId: TraktId) = stringPreferencesKey("key_getting_started_baseline_${userId.value}")

    private fun <T> MutablePreferences.put(
        key: Preferences.Key<String>,
        value: T?,
        serializer: KSerializer<T>,
    ) {
        if (value == null) {
            remove(key)
        } else {
            this[key] = GettingStartedRecord.json.encodeToString(serializer, value)
        }
    }

    private fun <T> decode(
        value: String?,
        serializer: KSerializer<T>,
    ): T? {
        if (value == null) return null
        return runCatching { GettingStartedRecord.json.decodeFromString(serializer, value) }.getOrNull()
    }
}
