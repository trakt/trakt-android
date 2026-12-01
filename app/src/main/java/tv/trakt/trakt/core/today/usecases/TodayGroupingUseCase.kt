package tv.trakt.trakt.core.today.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import tv.trakt.trakt.core.today.overview.model.TodayGrouping

private val KEY_TODAY_GROUPING = stringPreferencesKey("key_today_grouping")

internal class TodayGroupingUseCase(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun getGrouping(): TodayGrouping? {
        val stored = dataStore.data.first()[KEY_TODAY_GROUPING]
        return TodayGrouping.entries.firstOrNull { it.value == stored }
    }

    suspend fun setGrouping(grouping: TodayGrouping) {
        dataStore.edit { it[KEY_TODAY_GROUPING] = grouping.value }
    }
}
