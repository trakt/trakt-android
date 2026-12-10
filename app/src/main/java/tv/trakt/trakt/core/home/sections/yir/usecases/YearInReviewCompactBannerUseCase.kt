package tv.trakt.trakt.core.home.sections.yir.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import kotlinx.coroutines.flow.first
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.YIR_2026_COMPACT_BANNER_ENABLED
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.YIR_2026_URL

internal const val YEAR_IN_REVIEW_YEAR = 2026

private val KEY_YIR_2026_HOME_BANNER_DISMISSED =
    booleanPreferencesKey("key_yir_2026_home_banner_dismissed")

internal class YearInReviewCompactBannerUseCase(
    private val dataStore: DataStore<Preferences>,
) {
    private val remoteConfig = Firebase.remoteConfig

    suspend fun loadBannerUrl(): String? {
        if (!remoteConfig.getBoolean(YIR_2026_COMPACT_BANNER_ENABLED)) {
            return null
        }

        val url = remoteConfig.getString(YIR_2026_URL)
        if (url.isBlank()) {
            return null
        }

        val dismissed = dataStore.data.first()[KEY_YIR_2026_HOME_BANNER_DISMISSED] ?: false
        if (dismissed) {
            return null
        }

        return url
    }

    suspend fun dismissBanner() {
        dataStore.edit { prefs ->
            prefs[KEY_YIR_2026_HOME_BANNER_DISMISSED] = true
        }
    }
}
