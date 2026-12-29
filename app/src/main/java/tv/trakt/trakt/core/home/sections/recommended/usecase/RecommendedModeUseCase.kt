package tv.trakt.trakt.core.home.sections.recommended.usecase

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import tv.trakt.trakt.core.featureflags.model.FeatureFlag
import tv.trakt.trakt.core.featureflags.usecases.FeatureFlagsUseCase
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase

private val KEY_RECOMMENDED_MODE = stringPreferencesKey("key_recommended_mode")

internal class RecommendedModeUseCase(
    private val dataStore: DataStore<Preferences>,
    private val featureFlagsUseCase: FeatureFlagsUseCase,
    private val observeFollowPeopleEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
) {
    fun observeMode(): Flow<RecommendedMode?> {
        return combine(
            featureFlagsUseCase.observeEnabled(FeatureFlag.AnticipatedRecommendations),
            observeFollowPeopleEnabledUseCase.observeEnabled(),
            dataStore.data,
        ) { anticipatedEnabled, followPeopleEnabled, prefs ->
            if (!anticipatedEnabled && !followPeopleEnabled) return@combine null
            RecommendedMode.entries.firstOrNull { it.name == prefs[KEY_RECOMMENDED_MODE] }
                ?: RecommendedMode.OutNow
        }.distinctUntilChanged()
    }

    suspend fun setMode(mode: RecommendedMode) {
        dataStore.edit { it[KEY_RECOMMENDED_MODE] = mode.name }
    }
}
