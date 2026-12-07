package tv.trakt.trakt.core.summary.episodes.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.flow.first

private val KEY_EPISODE_SWIPE_HINT_SEEN = booleanPreferencesKey("key_episode_swipe_hint_seen")

internal class EpisodeSwipeHintUseCase(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun isHintPending(): Boolean {
        return dataStore.data.first()[KEY_EPISODE_SWIPE_HINT_SEEN] != true
    }

    suspend fun dismissHint() {
        dataStore.updateData {
            it.toMutablePreferences().apply {
                this[KEY_EPISODE_SWIPE_HINT_SEEN] = true
            }
        }
    }
}
