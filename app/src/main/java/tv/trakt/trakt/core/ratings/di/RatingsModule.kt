package tv.trakt.trakt.core.ratings.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.androidx.workmanager.dsl.worker
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.common.core.ratings.usecases.DeleteRatingUseCase
import tv.trakt.trakt.common.core.ratings.usecases.PostRatingUseCase
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.ratings.RemoveOrphanedRatingUseCase
import tv.trakt.trakt.core.ratings.allratings.AllRatingsViewModel
import tv.trakt.trakt.core.ratings.allratings.usecases.GetSeasonRatingsUseCase
import tv.trakt.trakt.core.ratings.data.work.PostRatingWorker
import tv.trakt.trakt.core.ratings.rateprompt.DefaultRatePromptManager
import tv.trakt.trakt.core.ratings.rateprompt.RatePromptManager
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia
import tv.trakt.trakt.core.ratings.rateprompt.ui.RatePromptViewModel
import tv.trakt.trakt.core.ratings.rateprompt.usecases.IsShowRatingCandidateUseCase
import tv.trakt.trakt.core.ratings.ui.ratingbar.UserRatingBarViewModel
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase

internal const val RATINGS_PREFERENCES = "ratings_preferences"

internal val ratingsDataModule = module {
    single<DataStore<Preferences>>(named(RATINGS_PREFERENCES)) {
        createStore(
            context = androidApplication(),
        )
    }

    single<RatePromptManager> {
        DefaultRatePromptManager(
            dataStore = get(named(RATINGS_PREFERENCES)),
            sessionManager = get(),
            checkInManager = get(),
            userRatingsUseCase = get(),
            userFavoritesUseCase = get(),
            updateUserSettingsUseCase = get(),
            userHistoryDataSource = get(),
            isShowRatingCandidateUseCase = get(),
            dataChanges = get(),
            getLocalizedTitlesUseCase = get(),
        )
    }

    factoryOf(::IsShowRatingCandidateUseCase)
}

internal val ratingsModule = module {
    viewModel { (media: RatePromptMedia) ->
        RatePromptViewModel(
            media = media,
            scheduleRatingUseCase = get(),
            sessionManager = get(),
            ratePromptManager = get(),
            updateMovieFavoritesUseCase = get(),
            errorsManager = get(),
            analytics = get(),
        )
    }

    viewModel { (showId: TraktId?) ->
        AllRatingsViewModel(
            showId = showId,
            getSeasonRatingsUseCase = get(),
        )
    }

    viewModelOf(::UserRatingBarViewModel)

    factoryOf(::GetSeasonRatingsUseCase)

    factoryOf(::ScheduleRatingUseCase)

    factoryOf(::PostRatingUseCase)

    factoryOf(::DeleteRatingUseCase)

    factoryOf(::RemoveOrphanedRatingUseCase)

    worker {
        PostRatingWorker(
            appContext = androidApplication(),
            workerParams = get(),
            sessionManager = get(),
            postRatingUseCase = get(),
            deleteRatingUseCase = get(),
            loadUserRatingUseCase = get(),
            dataChanges = get(),
            ratePromptManager = get(),
            offlineActions = get(),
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
        migrations = listOf(SharedPreferencesMigration(context, RATINGS_PREFERENCES)),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(RATINGS_PREFERENCES) },
    )
}
