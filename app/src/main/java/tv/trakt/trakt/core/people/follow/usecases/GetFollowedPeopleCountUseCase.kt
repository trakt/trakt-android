package tv.trakt.trakt.core.people.follow.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.first

private val KEY_FOLLOWED_COUNT = intPreferencesKey("key_cast_crew_followed_count")

/**
 * Remembers the last known count, so the next load can start with a matching skeleton.
 */
internal class GetFollowedPeopleCountUseCase(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun getCount(): Int {
        return dataStore.data.first()[KEY_FOLLOWED_COUNT] ?: 0
    }

    suspend fun setCount(count: Int) {
        dataStore.edit { it[KEY_FOLLOWED_COUNT] = count }
    }
}
