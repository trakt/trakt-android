package tv.trakt.trakt.common.core.tutorials

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey.RATING_BAR_SWIPE
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey.TODAY_FLIP_HINT
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey.WATCH_NOW_MORE

@Suppress("UNCHECKED_CAST")
internal class DefaultTutorialsManager(
    private val dataStore: DataStore<Preferences>,
) : TutorialsManager {
    override suspend fun get(key: TutorialKey): Boolean {
        val data = dataStore.data.first()
        return when (key) {
            WATCH_NOW_MORE -> data[booleanPreferencesKey(key.preferenceKey)] ?: false
            RATING_BAR_SWIPE -> data[booleanPreferencesKey(key.preferenceKey)] ?: false
            TODAY_FLIP_HINT -> data[booleanPreferencesKey(key.preferenceKey)] ?: false
        }
    }

    override suspend fun acknowledge(key: TutorialKey) {
        dataStore.edit {
            when (key) {
                WATCH_NOW_MORE -> it[booleanPreferencesKey(key.preferenceKey)] = true
                RATING_BAR_SWIPE -> it[booleanPreferencesKey(key.preferenceKey)] = true
                TODAY_FLIP_HINT -> it[booleanPreferencesKey(key.preferenceKey)] = true
            }
        }
    }
}
