package tv.trakt.trakt.core.user.usecases

import kotlinx.coroutines.flow.filter
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.data.local.PushTokenLocalSource

/**
 * The networking layer clears the session when the refresh token is rejected, which skips the
 * logout cleanup. A push token still marked as uploaded means that cleanup never ran.
 */
internal class LogoutExpiredSessionUseCase(
    private val sessionManager: SessionManager,
    private val localPushToken: PushTokenLocalSource,
    private val logoutUseCase: LogoutUserUseCase,
) {
    suspend fun observe() {
        sessionManager.observeProfile()
            .filter { it == null }
            .collect {
                if (sessionManager.isAuthenticated() || localPushToken.getUploadedToken() == null) {
                    return@collect
                }
                Timber.w("Session expired without logout, clearing user data")
                logoutUseCase.logoutUser()
            }
    }
}
