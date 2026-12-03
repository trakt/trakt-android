package tv.trakt.trakt.app.core.main.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first

private val KEY_SHOW_SPLASH = booleanPreferencesKey("key_show_splash")

internal class ShowSplashUseCase(
    private val mainDataStore: DataStore<Preferences>,
) {
    // True only on the first call: the splash is marked as shown right away.
    suspend fun shouldShow(): Boolean {
        val data = mainDataStore.data.first()
        val splashShown = data[KEY_SHOW_SPLASH] ?: false

        mainDataStore.edit {
            it[KEY_SHOW_SPLASH] = true
        }

        return !splashShown
    }
}
