package tv.trakt.trakt.core.summary.lore.usecases

import tv.trakt.trakt.common.data.remote.LoreRemoteSource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.lore.MediaLore

internal class GetMediaLoreUseCase(
    private val remoteSource: LoreRemoteSource,
) {
    suspend fun getLore(
        type: MediaType,
        slug: SlugId,
    ): MediaLore? {
        return remoteSource.getLore(
            type = type,
            slug = slug,
        )?.let(MediaLore::fromDto)
    }
}
