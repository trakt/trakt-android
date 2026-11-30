package tv.trakt.trakt.core.profile.sections.yir.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import kotlinx.coroutines.flow.first
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.YIR_2026_BANNER_ENABLED
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.YIR_2026_URL
import tv.trakt.trakt.core.profile.sections.yir.model.ProfileYearInReview

internal const val PROFILE_YEAR_IN_REVIEW_YEAR = 2026

private val KEY_YIR_2026_PROFILE_BANNER_DISMISSED =
    booleanPreferencesKey("key_yir_2026_profile_banner_dismissed")
private val KEY_YIR_2026_PROFILE_UPSELL_DISMISSED =
    booleanPreferencesKey("key_yir_2026_profile_upsell_dismissed")

internal class ProfileYearInReviewBannerUseCase(
    private val dataStore: DataStore<Preferences>,
) {
    private val remoteConfig = Firebase.remoteConfig

    suspend fun loadBanner(isVip: Boolean): ProfileYearInReview? {
        if (!remoteConfig.getBoolean(YIR_2026_BANNER_ENABLED)) {
            return null
        }

        val url = remoteConfig.getString(YIR_2026_URL)
        if (url.isBlank()) {
            return null
        }

        val banner = when {
            isVip -> ProfileYearInReview.Review(url)
            else -> ProfileYearInReview.Upsell
        }

        val dismissed = dataStore.data.first()[banner.dismissedKey] ?: false
        if (dismissed) {
            return null
        }

        return banner
    }

    suspend fun dismissBanner(banner: ProfileYearInReview) {
        dataStore.edit { prefs ->
            prefs[banner.dismissedKey] = true
        }
    }
}

private val ProfileYearInReview.dismissedKey: Preferences.Key<Boolean>
    get() = when (this) {
        is ProfileYearInReview.Review -> KEY_YIR_2026_PROFILE_BANNER_DISMISSED
        ProfileYearInReview.Upsell -> KEY_YIR_2026_PROFILE_UPSELL_DISMISSED
    }
