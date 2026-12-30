package tv.trakt.trakt.core.checkin.data.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
import android.graphics.Bitmap
import android.os.Build
import android.os.IBinder
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.android.ext.android.inject
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.common.ui.theme.colors.Purple500
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.notifications.TraktNotificationChannel
import tv.trakt.trakt.core.notifications.data.work.INTENT_NOTIFICATION_EXTRAS
import tv.trakt.trakt.core.notifications.data.work.INTENT_NOTIFICATION_TRIVIA_EXTRAS
import tv.trakt.trakt.core.notifications.model.NotificationIntentExtras
import tv.trakt.trakt.core.trivia.usecases.GetTriviaUseCase
import tv.trakt.trakt.resources.R
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

private const val SERVICE_ID = 997
private const val EXTRA_DATA = "data"
private const val MAIN_ACTIVITY_PATH = "tv.trakt.trakt.MainActivity"
private const val PROGRESS_MAX = 100
private const val THUMBNAIL_CORNER_FRACTION = 8f / 48f
private const val CHIP_TEXT_SIZE_SP = 14f
private const val CHIP_TEXT_MAX_WIDTH_DP = 72f

internal class CheckInService : Service() {
    private val checkInManager: CheckInManager by inject()
    private val sessionManager: SessionManager by inject()

    private val getTriviaUseCase: GetTriviaUseCase by inject()
    private var hasTrivia: Boolean = false

    private val imageLoader: ImageLoader by inject()
    private var thumbnail: Bitmap? = null

    private val scope = CoroutineScope(Dispatchers.Default)

    private var progressTimestamp: Instant = nowUtcInstant()
    private var progressJob: Job? = null
    private var isForeground = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true

        scope.launch {
            while (isActive) {
                delay(5.seconds)

                // Periodically check if the check-in is still active
                checkActive()
            }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val bundleData = requireNotNull(intent?.getBundleExtra(EXTRA_DATA)) {
            "Check-in service started without data!"
        }
        val serviceData = CheckInServiceData.fromBundle(bundleData)

        progressJob?.cancel()
        hasTrivia = false
        thumbnail = null

        val notification = setNotification(
            data = serviceData,
        )

        if (isForeground) {
            if (checkNotificationPermission(this)) {
                NotificationManagerCompat
                    .from(applicationContext)
                    .notify(SERVICE_ID, notification)
            }
        } else {
            try {
                @SuppressLint("InlinedApi")
                ServiceCompat.startForeground(
                    this@CheckInService,
                    SERVICE_ID,
                    notification,
                    FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
                isForeground = true
            } catch (error: IllegalStateException) {
                Timber.w(error, "Check-in service not allowed to enter the foreground")
                stopSelf()
                return START_NOT_STICKY
            }
        }

        progressJob = scope.launch {
            launch { checkTrivia(serviceData) }
            launch { loadThumbnail(serviceData) }

            while (isActive) {
                delay(5.seconds)

                // Update the notification progress
                updateProgress(serviceData)
            }
        }

        Timber.d("Check-in service started.")
        return START_NOT_STICKY
    }

    private suspend fun checkActive() {
        val now = nowUtcInstant()

        val needsCheck = now.minusSeconds(60) >= progressTimestamp
        if (!needsCheck) {
            return
        }

        try {
            checkInManager.checkActive()
            progressTimestamp = now
        } catch (error: Exception) {
            error.rethrowCancellation {
                progressTimestamp = now
                Timber.recordError(error)
            }
        }
    }

    private fun setNotification(data: CheckInServiceData): Notification {
        val now = nowUtcInstant().epochSecond
        val locale = AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()

        val startedAt = data.startedAt.epochSecond
        val expiresAt = data.expiresAt.epochSecond
        val afterCredits = data.afterCredits

        val endsAt = data.expiresAt.toLocal().format(
            DateTimeFormatter
                .ofLocalizedTime(FormatStyle.SHORT)
                .withLocale(locale),
        )

        // Ensure progress is at least 1 to show the progress bar
        val progress = ((now - startedAt).toFloat() / (expiresAt - startedAt).toFloat()) * PROGRESS_MAX
        val normalizedProgress = progress.toInt().coerceIn(1, PROGRESS_MAX)

        val seasonEpisodeText = if (data.extraValue1 != null && data.extraValue2 != null) {
            getString(R.string.episode_footer_season_episode, data.extraValue1, data.extraValue2)
        } else {
            null
        }

        val creditsText = if (afterCredits > 0) {
            "$afterCredits ${getString(R.string.header_post_credits)}"
        } else {
            null
        }

        val endsAtText = getString(R.string.text_ends_at, endsAt)
        val isLiveUpdate = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA
        val subText = when {
            seasonEpisodeText == null -> getString(R.string.button_text_checkin)
            isLiveUpdate -> listOfNotNull(seasonEpisodeText, data.episodeTitle).joinToString(" - ")
            else -> null
        }
        val contentText = listOfNotNull(
            seasonEpisodeText.takeUnless { isLiveUpdate },
            endsAtText,
            creditsText,
        ).joinToString(" - ")

        val notification = NotificationCompat
            .Builder(applicationContext, TraktNotificationChannel.CheckIn.id)
            .setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)
            .setSmallIcon(R.drawable.ic_trakt_icon_notification)
            .setSubText(subText)
            .setContentTitle(data.title)
            .setContentText(contentText)
            .setShowWhen(false)
            .setAutoCancel(false)
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(createChipText(data.title))
            .setLargeIcon(thumbnail)
            .setStyle(
                NotificationCompat.ProgressStyle()
                    // Android 16+ ignores the notification color for the bar, only segments can tint it.
                    .addProgressSegment(
                        NotificationCompat.ProgressStyle.Segment(PROGRESS_MAX).setColor(Purple500.toArgb()),
                    )
                    .setProgress(normalizedProgress),
            )
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(Purple500.toArgb())
            // Android 16+ never promotes a colorized notification to a Live Update.
            .setColorized(!isLiveUpdate)
            .setContentIntent(createNotificationIntent(data))

        if (hasTrivia) {
            notification.addAction(
                NotificationCompat.Action(
                    R.drawable.ic_trivia,
                    getString(R.string.list_title_trivia),
                    createTriviaNotificationIntent(data),
                ),
            )
        }

        return notification.build()
    }

    // The status bar chip drops its text entirely when less than half of it fits.
    private fun createChipText(title: String): String {
        val metrics = resources.displayMetrics
        val paint = TextPaint().apply {
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, CHIP_TEXT_SIZE_SP, metrics)
        }
        val maxWidth = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, CHIP_TEXT_MAX_WIDTH_DP, metrics)

        return TextUtils.ellipsize(title, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    private suspend fun updateProgress(serviceData: CheckInServiceData) {
        if (!checkNotificationPermission(this)) {
            // Missing notification permission, stop the service
            Timber.w("Missing POST_NOTIFICATIONS permission for check-in service")
            stopSelf()
            return
        }

        // Check if the check-in has ended
        val now = nowUtcInstant()
        if (serviceData.endsAt <= now) {
            Timber.d("Check-in ended, stopping service")
            try {
                when {
                    serviceData.expiresAt <= now -> checkInManager.stop()
                    else -> checkInManager.finish()
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
            stopSelf()
            return
        }

        NotificationManagerCompat
            .from(applicationContext)
            .notify(
                SERVICE_ID,
                setNotification(
                    data = serviceData,
                ),
            )
    }

    private suspend fun checkTrivia(serviceData: CheckInServiceData) {
        if (sessionManager.getProfile()?.isAnyVip != true) {
            // User is not VIP, no trivia available.
            return
        }

        try {
            val movieId = serviceData.mediaId.toTraktId()
            val showId = serviceData.extraId?.toTraktId()

            hasTrivia = when (serviceData.mediaType) {
                MediaType.Movie -> {
                    getTriviaUseCase.getTrivia(movieId, MediaType.Movie).facts.isNotEmpty()
                }
                MediaType.Episode if showId != null -> {
                    getTriviaUseCase.getTrivia(
                        showId,
                        MediaType.Show,
                    ).facts.isNotEmpty()
                }
                else -> {
                    false
                }
            }
        } catch (error: Exception) {
            // Trivia check failed, log the error but continue without trivia.
            error.rethrowCancellation {
                // Ignore 404 errors, as they simply mean no trivia is available.
                if (error.getHttpCode() != HTTP_ERROR_NOT_FOUND) {
                    Timber.recordError(error)
                }
            }
        }

        if (hasTrivia) {
            updateProgress(serviceData)
        }
    }

    private suspend fun loadThumbnail(serviceData: CheckInServiceData) {
        if (serviceData.mediaThumbnail.isNullOrBlank()) {
            return
        }

        val iconSize = resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_height)
        val request = ImageRequest.Builder(applicationContext)
            .data(serviceData.mediaThumbnail)
            .size(iconSize)
            .scale(Scale.FILL)
            .allowHardware(false)
            .build()

        val result = imageLoader.execute(request) as? SuccessResult ?: return
        thumbnail = result.image.toBitmap().toRoundedThumbnail()
        updateProgress(serviceData)
    }

    // Cuts fanart to its horizontal center and a poster to its upper part.
    private fun Bitmap.toRoundedThumbnail(): Bitmap {
        val side = minOf(width, height)
        val cropped = Bitmap.createBitmap(this, (width - side) / 2, 0, side, side)

        return RoundedBitmapDrawableFactory
            .create(resources, cropped)
            .apply {
                cornerRadius = side * THUMBNAIL_CORNER_FRACTION
                setAntiAlias(true)
            }
            .toBitmap(side, side)
    }

    private fun createNotificationIntent(data: CheckInServiceData): PendingIntent {
        val targetClass = Class.forName(MAIN_ACTIVITY_PATH)

        val notifyIntent = Intent(applicationContext, targetClass).apply {
            putExtra(
                INTENT_NOTIFICATION_EXTRAS,
                Json.encodeToString(
                    NotificationIntentExtras(
                        mediaId = data.mediaId,
                        mediaType = data.mediaType,
                        extraId = data.extraId,
                        extraValue1 = data.extraValue1,
                        extraValue2 = data.extraValue2,
                    ),
                ),
            )

            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            applicationContext,
            "${data.mediaType}-${data.mediaId}".hashCode(),
            notifyIntent,
            FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
        )
    }

    private fun createTriviaNotificationIntent(data: CheckInServiceData): PendingIntent {
        val targetClass = Class.forName(MAIN_ACTIVITY_PATH)

        val triviaMediaId = if (data.mediaType == MediaType.Episode) data.extraId ?: data.mediaId else data.mediaId
        val triviaMediaType = if (data.mediaType == MediaType.Episode) MediaType.Show else data.mediaType

        val notifyIntent = Intent(applicationContext, targetClass).apply {
            putExtra(
                INTENT_NOTIFICATION_TRIVIA_EXTRAS,
                Json.encodeToString(
                    NotificationIntentExtras(
                        mediaId = triviaMediaId,
                        mediaType = triviaMediaType,
                        mediaTitle = data.title,
                        mediaImage = data.mediaImage,
                    ),
                ),
            )

            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            applicationContext,
            "${data.mediaType}-${data.mediaId}-trivia".hashCode(),
            notifyIntent,
            FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
        )
    }

    override fun onDestroy() {
        progressJob?.cancel()
        progressJob = null
        isRunning = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(
            context: Context,
            data: CheckInServiceData,
        ) {
            if (!checkNotificationPermission(context)) {
                Timber.w("Missing POST_NOTIFICATIONS permission, cannot start check-in service")
                return
            }

            val intent = Intent(context, CheckInService::class.java).apply {
                putExtra(EXTRA_DATA, data.toBundle())
            }

            try {
                if (isRunning) {
                    // An app with a running foreground service may start services from the background.
                    context.startService(intent)
                } else {
                    context.startForegroundService(intent)
                }
            } catch (error: IllegalStateException) {
                Timber.w(error, "Check-in service start not allowed")
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, CheckInService::class.java)
            context.stopService(intent)
        }

        private fun checkNotificationPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                return true
            }

            val permission = ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            return permission == PackageManager.PERMISSION_GRANTED
        }
    }
}
