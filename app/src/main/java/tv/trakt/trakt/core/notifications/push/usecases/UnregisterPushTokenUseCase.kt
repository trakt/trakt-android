package tv.trakt.trakt.core.notifications.push.usecases

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import tv.trakt.trakt.common.data.local.PushTokenLocalSource
import tv.trakt.trakt.common.data.remote.UserRemoteSource
import kotlin.time.Duration.Companion.seconds

private val UNREGISTER_TIMEOUT = 5.seconds

internal class UnregisterPushTokenUseCase(
    private val remoteSource: UserRemoteSource,
    private val localSource: PushTokenLocalSource,
) {
    // Needs a valid session, so it runs before logout clears and revokes the access token.
    suspend fun unregisterToken() {
        if (localSource.getUploadedToken() == null) return

        try {
            withTimeoutOrNull(UNREGISTER_TIMEOUT) {
                remoteSource.deletePushToken(localSource.getDeviceId())
            } ?: Timber.w("Push token unregister timed out")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Timber.w(error, "Failed to unregister push token")
        }
    }
}
