package tv.trakt.trakt.common.core.tutorials

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey.RatingBarSwipe
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey.WatchNowMore

@Suppress("UNCHECKED_CAST")
internal class DefaultTutorialsManager(
    private val dataStore: DataStore<Preferences>,
) : TutorialsManager {
    override suspend fun get(key: TutorialKey): Boolean {
        val data = dataStore.data.first()
        return when (key) {
            WatchNowMore -> data[booleanPreferencesKey(key.preferenceKey)] ?: false
            RatingBarSwipe -> data[booleanPreferencesKey(key.preferenceKey)] ?: false
        }
    }

    override suspend fun acknowledge(key: TutorialKey) {
        dataStore.edit {
            when (key) {
                WatchNowMore -> it[booleanPreferencesKey(key.preferenceKey)] = true
                RatingBarSwipe -> it[booleanPreferencesKey(key.preferenceKey)] = true
            }
        }
    }
}
