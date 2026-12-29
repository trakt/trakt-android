package tv.trakt.trakt.core.people.follow.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first

private val KEY_FOLLOWING_ANYONE = booleanPreferencesKey("key_cast_crew_following_anyone")

/**
 * Remembers the last known answer, so the next load can start with a matching skeleton.
 */
internal class GetFollowingAnyoneUseCase(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun isFollowingAnyone(): Boolean {
        return dataStore.data.first()[KEY_FOLLOWING_ANYONE] ?: false
    }

    suspend fun setFollowingAnyone(followingAnyone: Boolean) {
        dataStore.edit { it[KEY_FOLLOWING_ANYONE] = followingAnyone }
    }
}
