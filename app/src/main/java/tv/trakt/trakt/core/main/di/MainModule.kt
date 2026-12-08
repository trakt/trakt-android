package tv.trakt.trakt.core.main.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.common.helpers.errors.DefaultGlobalErrorsManager
import tv.trakt.trakt.common.helpers.errors.GlobalErrorsManager
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.DefaultAppLifecycleProvider
import tv.trakt.trakt.core.home.sections.welcome.usecases.DismissWelcomeBannerUseCase
import tv.trakt.trakt.core.main.MainViewModel
import tv.trakt.trakt.core.main.ui.locked.LockedAccountViewModel
import tv.trakt.trakt.core.main.ui.maintenance.MaintenanceViewModel
import tv.trakt.trakt.core.main.ui.offline.OfflineViewModel
import tv.trakt.trakt.core.main.ui.seasonal.SeasonalSplashViewModel
import tv.trakt.trakt.core.main.usecases.DismissWelcomeUseCase
import tv.trakt.trakt.core.main.usecases.InstallPromptUseCase
import tv.trakt.trakt.core.main.usecases.LoadWhatsNewUseCase
import tv.trakt.trakt.core.main.usecases.MaintenanceModeUseCase
import tv.trakt.trakt.core.main.usecases.YearInReviewBannerUseCase
import tv.trakt.trakt.helpers.collapsing.CollapsingManager
import tv.trakt.trakt.helpers.collapsing.DefaultCollapsingManager
import tv.trakt.trakt.helpers.navigation.MediaNavigationDelegate
import tv.trakt.trakt.ui.components.backdropimage.BackdropImageViewModel
import tv.trakt.trakt.ui.components.dateselection.DateSelectionViewModel
import tv.trakt.trakt.ui.components.headerbar.HeaderBarViewModel

internal const val MAIN_PREFERENCES = "main_preferences"
internal const val WHATS_NEW_PREFERENCES = "whats_new_preferences"
internal const val COLLAPSING_PREFERENCES = "collapsing_preferences"

internal val mainModule = module {
    single<DataStore<Preferences>>(named(MAIN_PREFERENCES)) {
        createStore(
            context = androidApplication(),
            file = MAIN_PREFERENCES,
        )
    }

    single<DataStore<Preferences>>(named(COLLAPSING_PREFERENCES)) {
        createStore(
            context = androidApplication(),
            file = COLLAPSING_PREFERENCES,
        )
    }

    single<DataStore<Preferences>>(named(WHATS_NEW_PREFERENCES)) {
        createStore(
            context = androidApplication(),
            file = WHATS_NEW_PREFERENCES,
        )
    }

    single<CollapsingManager> {
        DefaultCollapsingManager(
            dataStore = get(named(COLLAPSING_PREFERENCES)),
        )
    }

    factoryOf(MediaNavigationDelegate::Factory)

    single<AppLifecycleProvider> {
        DefaultAppLifecycleProvider()
    }

    single<GlobalErrorsManager> {
        DefaultGlobalErrorsManager()
    }

    single<AppUpdateManager> {
        AppUpdateManagerFactory.create(androidApplication())
    }

    viewModelOf(::SeasonalSplashViewModel)
    viewModelOf(::LockedAccountViewModel)
    viewModelOf(::MaintenanceViewModel)
    viewModelOf(::OfflineViewModel)
    viewModelOf(::HeaderBarViewModel)
    viewModelOf(::BackdropImageViewModel)
    viewModelOf(::DateSelectionViewModel)

    factoryOf(::MaintenanceModeUseCase)

    viewModel {
        MainViewModel(
            scheduleNotificationsUseCase = get(),
            sessionManager = get(),
            checkInManager = get(),
            ratePromptManager = get(),
            loadUserProgressUseCase = get(),
            loadUserWatchlistUseCase = get(),
            loadUserListsUseCase = get(),
            loadUserRatingsUseCase = get(),
            loadUserFavoritesUseCase = get(),
            observeAuthCodeUseCase = get(),
            authorizeUseCase = get(),
            getUserUseCase = get(),
            logoutUseCase = get(),
            dismissWelcomeUseCase = get(),
            inAppReviewUseCase = get(),
            installPromptUseCase = get(),
            yearInReviewBannerUseCase = get(),
            monthReviewBannerUseCase = get(),
            inAppUpdateManager = get(),
            errorsManager = get(),
            widgetsUpdates = get(),
            getLivingPosterUseCase = get(),
            featureFlagsUseCase = get(),
            observeUserTierStateUseCase = get(),
            analytics = get(),
        )
    }

    factory {
        DismissWelcomeUseCase(
            mainDataStore = get(named(MAIN_PREFERENCES)),
        )
    }

    factory {
        InstallPromptUseCase(
            mainDataStore = get(named(MAIN_PREFERENCES)),
        )
    }

    factory {
        YearInReviewBannerUseCase(
            mainDataStore = get(named(MAIN_PREFERENCES)),
        )
    }

    factory {
        DismissWelcomeBannerUseCase(
            mainDataStore = get(named(MAIN_PREFERENCES)),
        )
    }

    factory {
        LoadWhatsNewUseCase(
            dataStore = get(named(WHATS_NEW_PREFERENCES)),
        )
    }
}

private fun createStore(
    context: Context,
    file: String,
): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() },
        ),
        migrations = listOf(SharedPreferencesMigration(context, file)),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(file) },
    )
}
