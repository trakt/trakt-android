package tv.trakt.trakt.core.settings.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import tv.trakt.trakt.common.data.remote.StreamingRemoteSource
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.common.model.streamings.fromDto

internal class GetStreamingSourcesByCountryUseCase(
    private val remoteSource: StreamingRemoteSource,
) {
    suspend fun getSources(): ImmutableMap<String, ImmutableList<StreamingSource>> {
        return remoteSource.getStreamingSourcesByCountry()
            .mapValues { (_, sources) ->
                sources
                    .map { StreamingSource.fromDto(it) }
                    .toImmutableList()
            }
            .toImmutableMap()
    }
}
