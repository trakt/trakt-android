package tv.trakt.trakt.core.summary.related.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.core.summary.related.usecases.RelatedModeUseCase

internal const val RELATED_PREFERENCES = "related_preferences_mobile"

internal val relatedModule = module {
    single<DataStore<Preferences>>(named(RELATED_PREFERENCES)) {
        createStore(
            context = androidApplication(),
        )
    }

    factory {
        RelatedModeUseCase(
            dataStore = get(named(RELATED_PREFERENCES)),
            featureFlagsUseCase = get(),
        )
    }
}

private fun createStore(context: Context): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() },
        ),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(RELATED_PREFERENCES) },
    )
}
