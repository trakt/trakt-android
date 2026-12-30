package tv.trakt.trakt

import android.app.Application
import android.app.NotificationManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.crashlytics
import com.jakewharton.processphoenix.ProcessPhoenix
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import timber.log.Timber
import tv.trakt.trakt.app.TvActivity
import tv.trakt.trakt.common.analytics.di.analyticsModule
import tv.trakt.trakt.common.auth.di.commonAuthModule
import tv.trakt.trakt.common.core.lists.di.manageListsModule
import tv.trakt.trakt.common.core.search.di.commonSearchModule
import tv.trakt.trakt.common.core.streamings.di.streamingsDataModule
import tv.trakt.trakt.common.core.streamings.di.streamingsModule
import tv.trakt.trakt.common.core.sync.changes.di.dataChangesModule
import tv.trakt.trakt.common.core.translations.di.translationsModule
import tv.trakt.trakt.common.core.tutorials.di.tutorialsModule
import tv.trakt.trakt.common.data.local.di.localSourcesModule
import tv.trakt.trakt.common.data.remote.di.remoteSourcesModule
import tv.trakt.trakt.common.firebase.config.RemoteConfigManager
import tv.trakt.trakt.common.firebase.config.di.remoteConfigModule
import tv.trakt.trakt.common.firebase.inappreview.di.inAppReviewModule
import tv.trakt.trakt.common.helpers.coil.coilModule
import tv.trakt.trakt.common.helpers.coil.registerCoilImageLoader
import tv.trakt.trakt.common.helpers.extensions.isTelevision
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider.State.Background
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider.State.Foreground
import tv.trakt.trakt.common.networking.di.networkingApiModule
import tv.trakt.trakt.common.networking.di.networkingModule
import tv.trakt.trakt.core.applinks.di.appLinksModule
import tv.trakt.trakt.core.auth.di.authModule
import tv.trakt.trakt.core.billing.di.billingModule
import tv.trakt.trakt.core.calendar.di.calendarModule
import tv.trakt.trakt.core.checkin.data.wear.WearCheckInSync
import tv.trakt.trakt.core.checkin.di.checkInModule
import tv.trakt.trakt.core.comments.di.commentsDataModule
import tv.trakt.trakt.core.comments.di.commentsModule
import tv.trakt.trakt.core.discover.di.discoverModule
import tv.trakt.trakt.core.featureflags.di.featureFlagsModule
import tv.trakt.trakt.core.filters.di.filtersModule
import tv.trakt.trakt.core.gettingstarted.di.gettingStartedModule
import tv.trakt.trakt.core.home.di.homeDataModule
import tv.trakt.trakt.core.home.di.homeModule
import tv.trakt.trakt.core.inreview.di.inReviewModule
import tv.trakt.trakt.core.klipy.di.gifPickerModule
import tv.trakt.trakt.core.lists.di.listsDataModule
import tv.trakt.trakt.core.lists.di.listsModule
import tv.trakt.trakt.core.main.di.mainModule
import tv.trakt.trakt.core.mixtape.di.mixtapeModule
import tv.trakt.trakt.core.movies.di.moviesModule
import tv.trakt.trakt.core.notes.di.notesModule
import tv.trakt.trakt.core.notifications.TraktNotificationChannel
import tv.trakt.trakt.core.notifications.TraktNotificationChannelGroup
import tv.trakt.trakt.core.notifications.TraktNotificationChannelGroup.CheckIn
import tv.trakt.trakt.core.notifications.TraktNotificationChannelGroup.Media
import tv.trakt.trakt.core.notifications.TraktNotificationChannelGroup.Recap
import tv.trakt.trakt.core.notifications.TraktNotificationChannelGroup.Social
import tv.trakt.trakt.core.notifications.di.notificationsModule
import tv.trakt.trakt.core.offline.di.offlineModule
import tv.trakt.trakt.core.people.di.peopleModule
import tv.trakt.trakt.core.people.follow.di.peopleFollowModule
import tv.trakt.trakt.core.profile.di.profileDataModule
import tv.trakt.trakt.core.profile.di.profileModule
import tv.trakt.trakt.core.ratings.di.ratingsDataModule
import tv.trakt.trakt.core.ratings.di.ratingsModule
import tv.trakt.trakt.core.reactions.di.reactionsModule
import tv.trakt.trakt.core.report.di.reportModule
import tv.trakt.trakt.core.search.di.searchModule
import tv.trakt.trakt.core.settings.di.settingsDataModule
import tv.trakt.trakt.core.settings.di.settingsModule
import tv.trakt.trakt.core.share.di.shareModule
import tv.trakt.trakt.core.shows.di.showsModule
import tv.trakt.trakt.core.streamings.di.allStreamingsModule
import tv.trakt.trakt.core.summary.awards.di.awardsModule
import tv.trakt.trakt.core.summary.credits.di.allCreditsModule
import tv.trakt.trakt.core.summary.episodes.di.episodeDetailsModule
import tv.trakt.trakt.core.summary.history.di.mediaHistoryModule
import tv.trakt.trakt.core.summary.livingposter.di.livingPosterModule
import tv.trakt.trakt.core.summary.lore.di.loreModule
import tv.trakt.trakt.core.summary.movies.di.movieDetailsModule
import tv.trakt.trakt.core.summary.people.di.personDetailsModule
import tv.trakt.trakt.core.summary.recap.di.recapModule
import tv.trakt.trakt.core.summary.related.di.relatedModule
import tv.trakt.trakt.core.summary.sentiment.di.sentimentModule
import tv.trakt.trakt.core.summary.shows.di.showDetailsModule
import tv.trakt.trakt.core.summary.social.di.mediaSocialActivityModule
import tv.trakt.trakt.core.summary.soundtrack.di.soundtrackModule
import tv.trakt.trakt.core.sync.di.syncModule
import tv.trakt.trakt.core.today.di.todayDataModule
import tv.trakt.trakt.core.today.di.todayModule
import tv.trakt.trakt.core.trivia.di.triviaModule
import tv.trakt.trakt.core.user.usecases.LogoutExpiredSessionUseCase
import tv.trakt.trakt.core.userprofile.di.userProfileModule
import tv.trakt.trakt.core.vipveteran.di.vipVeteranModule
import tv.trakt.trakt.helpers.player.di.youTubePlayerModule
import tv.trakt.trakt.ui.components.dateselection.otherdatepicker.di.otherDatePickerModule
import tv.trakt.trakt.widgets.di.widgetsModule

internal class TraktApplication : Application() {
    private val appLifecycleProvider by lazy {
        inject<AppLifecycleProvider>()
    }

    override fun onCreate() {
        if (ProcessPhoenix.isPhoenixProcess(this)) {
            return
        }

        super.onCreate()
        setupKoin()
        setupTimber()
        setupNotificationChannels()
        setupProcessLifecycle()

        FirebaseApp.initializeApp(this)
        setupFirebaseConfig()
        setupFirebaseCrashlytics()

        registerCoilImageLoader { get() }
        observeExpiredSession()
        observeWearCheckIn()
    }

    fun setupFirebaseCrashlytics() {
        Firebase.crashlytics.isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
    }

    fun setupFirebaseConfig() {
        get<RemoteConfigManager>().setup()
    }

    fun setupKoin() {
        if (isTelevision()) {
            TvActivity.setupKoin(this)
            return
        }

        startKoin {
            androidContext(applicationContext)
            androidLogger()

            workManagerFactory()

            modules(
                networkingModule,
                networkingApiModule,
                coilModule,
                mainModule,
                gettingStartedModule,
                appLinksModule,
                authModule,
                filtersModule,
                tutorialsModule,
                commonAuthModule,
                calendarModule,
                homeModule,
                homeDataModule,
                discoverModule,
                mixtapeModule,
                dataChangesModule,
                showsModule,
                showDetailsModule,
                episodeDetailsModule,
                moviesModule,
                movieDetailsModule,
                mediaHistoryModule,
                mediaSocialActivityModule,
                profileModule,
                profileDataModule,
                remoteSourcesModule,
                localSourcesModule,
                peopleModule,
                peopleFollowModule,
                personDetailsModule,
                searchModule,
                streamingsDataModule,
                streamingsModule,
                allStreamingsModule,
                commentsDataModule,
                relatedModule,
                commentsModule,
                notesModule,
                reportModule,
                triviaModule,
                soundtrackModule,
                livingPosterModule,
                loreModule,
                recapModule,
                awardsModule,
                vipVeteranModule,
                sentimentModule,
                allCreditsModule,
                listsModule,
                listsDataModule,
                manageListsModule,
                commonSearchModule,
                reactionsModule,
                ratingsDataModule,
                offlineModule,
                ratingsModule,
                syncModule,
                notificationsModule,
                settingsModule,
                settingsDataModule,
                featureFlagsModule,
                billingModule,
                checkInModule,
                inAppReviewModule,
                analyticsModule,
                remoteConfigModule,
                translationsModule,
                gifPickerModule,
                userProfileModule,
                youTubePlayerModule,
                inReviewModule,
                shareModule,
                widgetsModule,
                otherDatePickerModule,
                todayDataModule,
                todayModule,
            )
        }
    }

    private fun setupProcessLifecycle() {
        val observer = AppLifecycleObserver(appLifecycleProvider.value)
        ProcessLifecycleOwner.get().lifecycle.addObserver(observer)
    }

    private fun observeExpiredSession() {
        if (isTelevision()) {
            return
        }

        ProcessLifecycleOwner.get().lifecycleScope.launch {
            get<LogoutExpiredSessionUseCase>().observe()
        }
    }

    private fun observeWearCheckIn() {
        if (isTelevision()) {
            return
        }

        ProcessLifecycleOwner.get().lifecycleScope.launch {
            get<WearCheckInSync>().observe()
        }
    }

    fun setupTimber() {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }

    fun setupNotificationChannels() {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        TraktNotificationChannelGroup.entries.forEach {
            notificationManager
                .createNotificationChannelGroup(it.createChannelGroup())
        }

        TraktNotificationChannel.entries.forEach { channel ->
            notificationManager
                .createNotificationChannel(
                    channel.createChannel().apply {
                        group = when (channel) {
                            TraktNotificationChannel.CheckIn -> CheckIn.id
                            TraktNotificationChannel.MonthReview -> Recap.id
                            TraktNotificationChannel.SocialComments,
                            TraktNotificationChannel.SocialReactions,
                            TraktNotificationChannel.SocialFollowers,
                            TraktNotificationChannel.SocialCollaborations,
                            -> Social.id
                            TraktNotificationChannel.OfflineSync -> null
                            else -> Media.id
                        }
                    },
                )
        }
    }
}

private class AppLifecycleObserver(
    private val appLifecycleProvider: AppLifecycleProvider,
) : DefaultLifecycleObserver {
    override fun onStart(owner: LifecycleOwner) {
        Timber.d("App in foreground")
        appLifecycleProvider.notify(Foreground)
    }

    override fun onStop(owner: LifecycleOwner) {
        appLifecycleProvider.notify(Background)
        Timber.d("App in background")
    }
}
