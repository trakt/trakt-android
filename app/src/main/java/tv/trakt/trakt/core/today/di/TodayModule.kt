package tv.trakt.trakt.core.today.di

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
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.core.today.data.local.TodayLocalSource
import tv.trakt.trakt.core.today.overview.TodayOverviewViewModel
import tv.trakt.trakt.core.today.pill.TodayPillViewModel
import tv.trakt.trakt.core.today.stories.TodayStoriesViewModel
import tv.trakt.trakt.core.today.stories.details.TodayPosterDetailsViewModel
import tv.trakt.trakt.core.today.stories.watched.TodayWatchedViewModel
import tv.trakt.trakt.core.today.stories.watchlist.TodayWatchlistViewModel
import tv.trakt.trakt.core.today.usecases.GetTodayDetailsUseCase
import tv.trakt.trakt.core.today.usecases.GetTodayForYouUseCase
import tv.trakt.trakt.core.today.usecases.GetTodayOverviewUseCase
import tv.trakt.trakt.core.today.usecases.GetTodayStoriesUseCase
import tv.trakt.trakt.core.today.usecases.TodayGroupingUseCase
import tv.trakt.trakt.core.today.usecases.UpdateTodayHistoryUseCase
import tv.trakt.trakt.core.today.usecases.UpdateTodayWatchlistUseCase

internal val todayDataModule = module {
    singleOf(::TodayLocalSource)
}

private const val TODAY_PREFERENCES = "today_preferences_mobile"

internal val todayModule = module {
    single<DataStore<Preferences>>(named(TODAY_PREFERENCES)) {
        createStore(
            context = androidApplication(),
        )
    }

    factory {
        TodayGroupingUseCase(
            dataStore = get(named(TODAY_PREFERENCES)),
        )
    }
    factoryOf(::GetTodayStoriesUseCase)
    factoryOf(::GetTodayOverviewUseCase)
    factoryOf(::GetTodayDetailsUseCase)
    factoryOf(::UpdateTodayWatchlistUseCase)
    factoryOf(::GetTodayForYouUseCase)
    factoryOf(::UpdateTodayHistoryUseCase)

    viewModelOf(::TodayPillViewModel)
    viewModelOf(::TodayStoriesViewModel)
    viewModelOf(::TodayOverviewViewModel)
    viewModel { (media: TodayMedia) ->
        TodayPosterDetailsViewModel(
            media = media,
            getTodayDetailsUseCase = get(),
            sessionManager = get(),
        )
    }
    viewModel { (item: TodayForYouItem) ->
        TodayWatchedViewModel(
            item = item,
            updateHistoryUseCase = get(),
            analytics = get(),
        )
    }
    viewModel { (media: TodayMedia) ->
        TodayWatchlistViewModel(
            media = media,
            updateWatchlistUseCase = get(),
            dataChanges = get(),
            sessionManager = get(),
            errorsManager = get(),
            analytics = get(),
        )
    }
}

private fun createStore(context: Context): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() },
        ),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(TODAY_PREFERENCES) },
    )
}
