package tv.trakt.trakt.core.home.sections.yir.usecases

import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.YIR_2026_COMPACT_BANNER_ENABLED
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.YIR_2026_URL

internal class YearInReviewCompactBannerUseCase {
    private val remoteConfig = Firebase.remoteConfig

    fun loadBannerUrl(): String? {
        if (!remoteConfig.getBoolean(YIR_2026_COMPACT_BANNER_ENABLED)) {
            return null
        }

        return remoteConfig.getString(YIR_2026_URL).ifBlank { null }
    }
}
