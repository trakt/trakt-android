package tv.trakt.trakt.core.summary.lore.usecases

import tv.trakt.trakt.common.data.remote.LoreRemoteSource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.MediaLore

internal class GetMediaLoreUseCase(
    private val remoteSource: LoreRemoteSource,
) {
    suspend fun getLore(
        type: MediaType,
        id: TraktId,
    ): MediaLore? {
        return remoteSource.getLore(
            type = type,
            id = id,
        )?.let(MediaLore::fromDto)
    }
}
