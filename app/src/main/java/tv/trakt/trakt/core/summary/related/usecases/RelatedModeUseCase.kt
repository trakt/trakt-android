package tv.trakt.trakt.core.summary.related.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tv.trakt.trakt.core.summary.related.model.RelatedMode

private val KEY_RELATED_MODE = stringPreferencesKey("key_related_mode")

internal class RelatedModeUseCase(
    private val dataStore: DataStore<Preferences>,
) {
    fun observeMode(): Flow<RelatedMode> {
        return dataStore.data
            .map { prefs ->
                RelatedMode.entries.firstOrNull { it.name == prefs[KEY_RELATED_MODE] }
                    ?: RelatedMode.Personal
            }.distinctUntilChanged()
    }

    suspend fun setMode(mode: RelatedMode) {
        dataStore.edit { it[KEY_RELATED_MODE] = mode.name }
    }
}
