package tv.trakt.trakt.core.offline.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.factoryOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.core.offline.OfflineActionsExecutor
import tv.trakt.trakt.core.offline.OfflineSyncNotifier
import tv.trakt.trakt.core.offline.data.OfflineActionsLocalSource
import tv.trakt.trakt.core.offline.data.work.OfflineSyncWorker
import tv.trakt.trakt.core.offline.usecases.ReplayOfflineActionUseCase

private const val OFFLINE_ACTIONS_PREFERENCES = "offline_actions_preferences"

internal val offlineModule = module {
    single<DataStore<Preferences>>(named(OFFLINE_ACTIONS_PREFERENCES)) {
        createStore(androidContext())
    }

    single {
        OfflineActionsLocalSource(
            dataStore = get(named(OFFLINE_ACTIONS_PREFERENCES)),
        )
    }

    single {
        OfflineActionsExecutor(
            appContext = androidContext(),
            localSource = get(),
            analytics = get(),
            errorsManager = get(),
        )
    }

    single {
        OfflineSyncNotifier(
            appContext = androidContext(),
            localSource = get(),
            enableNotificationsUseCase = get(),
        )
    }

    factoryOf(::ReplayOfflineActionUseCase)

    workerOf(::OfflineSyncWorker)
}

private fun createStore(context: Context): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() },
        ),
        produceFile = { context.preferencesDataStoreFile(OFFLINE_ACTIONS_PREFERENCES) },
    )
}
