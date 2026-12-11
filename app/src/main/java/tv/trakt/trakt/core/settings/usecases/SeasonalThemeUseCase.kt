package tv.trakt.trakt.core.settings.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.SEASONAL_THEME
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.ui.theme.model.SeasonalListParams
import tv.trakt.trakt.ui.theme.model.SeasonalListRequest
import tv.trakt.trakt.ui.theme.model.SeasonalTheme
import tv.trakt.trakt.ui.theme.model.toListParams

internal class SeasonalThemeUseCase(
    private val dataStore: DataStore<Preferences>,
    private val clearDiscoverCaches: ClearSeasonalDiscoverCachesUseCase,
    private val analytics: Analytics,
) {
    private val remoteConfig = Firebase.remoteConfig

    fun currentSeason(): SeasonalTheme? {
        return SeasonalTheme.fromRemoteValue(
            remoteConfig.getString(SEASONAL_THEME),
        )
    }

    fun observeSeason(): Flow<SeasonalTheme?> {
        return dataStore.data
            .map { currentSeason() }
            .distinctUntilChanged()
    }

    fun observeActive(): Flow<SeasonalTheme?> {
        return dataStore.data.map { prefs ->
            val season = currentSeason() ?: return@map null
            val enabled = prefs[enabledKey(season)] ?: true
            season.takeIf { enabled }
        }
    }

    fun observePendingSplash(): Flow<SeasonalTheme?> {
        return dataStore.data.map { prefs ->
            val season = currentSeason() ?: return@map null
            val shown = prefs[splashShownKey(season)] ?: false
            season.takeIf { !shown }
        }
    }

    suspend fun markSplashShown(season: SeasonalTheme) {
        clearDiscoverCaches.clear()
        dataStore.edit { prefs ->
            prefs[splashShownKey(season)] = true
        }
    }

    suspend fun activeSeason(): SeasonalTheme? {
        return observeActive().first()
    }

    suspend fun listParams(
        section: DiscoverSection,
        filters: GlobalFilter,
    ): SeasonalListParams {
        return activeSeason().toListParams(
            SeasonalListRequest(
                section = section,
                filters = filters,
                today = nowLocalDay(),
            ),
        )
    }

    suspend fun setEnabled(
        season: SeasonalTheme,
        enabled: Boolean,
    ) {
        if (enabled) {
            clearDiscoverCaches.clear()
        }
        dataStore.edit { prefs ->
            prefs[enabledKey(season)] = enabled
        }
        analytics.logSeasonalFilter(id = season.remoteValue, enabled = enabled)
    }

    private fun splashShownKey(season: SeasonalTheme): Preferences.Key<Boolean> {
        return seasonKey(prefix = "key_seasonal_splash_shown", season = season)
    }

    private fun enabledKey(season: SeasonalTheme): Preferences.Key<Boolean> {
        return seasonKey(prefix = "key_seasonal_theme_enabled", season = season)
    }

    private fun seasonKey(
        prefix: String,
        season: SeasonalTheme,
    ): Preferences.Key<Boolean> {
        val year = season.seasonYear(nowLocalDay())
        return booleanPreferencesKey("${prefix}_${season.remoteValue}_$year")
    }
}
