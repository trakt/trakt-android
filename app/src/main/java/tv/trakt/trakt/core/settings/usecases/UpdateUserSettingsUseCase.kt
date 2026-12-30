package tv.trakt.trakt.core.settings.usecases

import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.data.remote.UserRemoteSource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.settings.model.EmailUpdateResult

internal class UpdateUserSettingsUseCase(
    private val remoteSource: UserRemoteSource,
    private val sessionManager: SessionManager,
) {
    suspend fun updateDisplayName(displayName: String?) {
        remoteSource.updateProfileDisplayName(displayName)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateLocation(location: String?) {
        remoteSource.updateProfileLocation(location)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateUsername(username: String) {
        remoteSource.updateProfileUsername(username)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateEmail(email: String): EmailUpdateResult {
        remoteSource.updateProfileEmail(email)

        return try {
            val profile = remoteSource.getProfile()
            sessionManager.saveProfile(profile)
            when {
                profile.email.equals(email, ignoreCase = true) -> EmailUpdateResult.Updated
                else -> EmailUpdateResult.PendingApproval
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.w(error, "Unable to refresh profile after email update")
            }
            EmailUpdateResult.Unverified
        }
    }

    suspend fun updateAbout(about: String?) {
        remoteSource.updateProfileAbout(about)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateMultiplePlays(enabled: Boolean) {
        remoteSource.updateMultiplePlays(enabled)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateRatingsPrompt(enabled: Boolean) {
        remoteSource.updateRatingPrompts(enabled)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateHideSpoilers(hidden: Boolean) {
        remoteSource.updateHideSpoilers(hidden)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateGenres(
        liked: List<MediaGenre>,
        disliked: List<MediaGenre>,
    ) {
        remoteSource.updateGenres(
            liked = liked,
            disliked = disliked,
        )
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateStreamingCountry(country: String) {
        remoteSource.updateStreamingCountry(country)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateStreamingFavorites(favorites: List<String>) {
        remoteSource.updateStreamingFavorites(favorites)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updatePrivateAccount(enabled: Boolean) {
        remoteSource.updatePrivateAccount(enabled)
        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }

    suspend fun updateCoverImage(
        mediaId: TraktId?,
        mediaType: MediaType?,
    ) {
        remoteSource.updateCoverImage(
            mediaId = mediaId,
            mediaType = mediaType,
        )

        remoteSource.getProfile().let {
            sessionManager.saveProfile(it)
        }
    }
}
