package tv.trakt.trakt.core.summary.lore.usecases

import tv.trakt.trakt.common.data.local.LoreLocalSource
import tv.trakt.trakt.common.data.remote.LoreRemoteSource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.MediaLore

internal class GetMediaLoreUseCase(
    private val remoteSource: LoreRemoteSource,
    private val localSource: LoreLocalSource,
) {
    suspend fun getLore(
        type: MediaType,
        id: TraktId,
        isVip: Boolean,
    ): MediaLore? {
        val key = LoreLocalSource.Key(
            type = type,
            id = id,
            isVip = isVip,
        )
        localSource.getLore(key)?.let { return it }

        val lore = remoteSource.getLore(
            type = type,
            id = id,
        )?.let(MediaLore::fromDto)

        if (lore != null) {
            localSource.upsertLore(key = key, lore = lore)
        }
        return lore
    }
}
