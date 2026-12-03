package tv.trakt.trakt.core.auth.usecase

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import tv.trakt.trakt.core.auth.ConfigAuth

internal data class PendingAuthCode(
    val code: String,
    val codeVerifier: String?,
    val redirectUri: String,
)

internal class ObserveAuthCodeUseCase(
    private val authorizePreferences: DataStore<Preferences>,
) {
    // Each code is emitted once: its stored keys are cleared before it is handed over.
    fun observe(): Flow<PendingAuthCode> {
        return authorizePreferences.data.mapNotNull { preferences ->
            val code = preferences[authCodeKey] ?: return@mapNotNull null
            val pending = PendingAuthCode(
                code = code,
                codeVerifier = preferences[codeVerifierKey],
                redirectUri = preferences[authRedirectUriKey] ?: ConfigAuth.OAUTH_REDIRECT_URI,
            )
            authorizePreferences.edit {
                it.remove(authCodeKey)
                it.remove(codeVerifierKey)
                it.remove(authRedirectUriKey)
                it.remove(forceLoginKey)
            }
            pending
        }
    }
}
