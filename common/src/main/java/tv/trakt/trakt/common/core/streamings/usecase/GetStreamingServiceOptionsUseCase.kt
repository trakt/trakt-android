package tv.trakt.trakt.common.core.streamings.usecase

import timber.log.Timber
import tv.trakt.trakt.common.Config
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.streamings.model.StreamingServiceOptions
import tv.trakt.trakt.common.data.remote.StreamingRemoteSource
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.common.model.streamings.fromDto

class GetStreamingServiceOptionsUseCase(
    private val remoteSource: StreamingRemoteSource,
    private val sessionManager: SessionManager,
) {
    suspend fun getOptions(countryCode: String? = null): StreamingServiceOptions {
        val streamings = sessionManager.getProfile()?.streamings
        val country = countryCode ?: streamings?.country ?: Config.DEFAULT_COUNTRY_CODE

        return StreamingServiceOptions.build(
            countryCode = country,
            favorites = streamings?.favorites.orEmpty(),
            sources = loadSources(country),
        )
    }

    private suspend fun loadSources(country: String): List<StreamingSource> {
        return try {
            remoteSource.getStreamingSourcesForCountry(country).map { StreamingSource.fromDto(it) }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            emptyList()
        }
    }
}
