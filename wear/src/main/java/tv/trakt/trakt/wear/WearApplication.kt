package tv.trakt.trakt.wear

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import timber.log.Timber
import tv.trakt.trakt.wear.core.checkin.di.checkInModule

internal class WearApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        Firebase.crashlytics.isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        startKoin {
            androidContext(applicationContext)
            modules(checkInModule)
        }
    }
}
