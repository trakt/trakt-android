package tv.trakt.trakt.core.klipy.usecases

import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.core.klipy.model.GifCategory
import tv.trakt.trakt.common.core.klipy.model.GifPage
import tv.trakt.trakt.common.core.klipy.model.GifsQuery
import tv.trakt.trakt.common.data.remote.GifsRemoteSource

internal class GetGifsUseCase(
    private val remoteSource: GifsRemoteSource,
) {
    suspend fun getCategories(customerId: String?): ImmutableList<GifCategory> {
        return remoteSource.getCategories(customerId = customerId)
    }

    suspend fun getTrendingGifs(query: GifsQuery): GifPage {
        return remoteSource.getTrendingGifs(query)
    }

    suspend fun searchGifs(query: GifsQuery): GifPage {
        return remoteSource.searchGifs(query)
    }
}
