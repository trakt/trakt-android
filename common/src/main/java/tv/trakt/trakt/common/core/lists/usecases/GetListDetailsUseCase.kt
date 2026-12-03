package tv.trakt.trakt.common.core.lists.usecases

import tv.trakt.trakt.common.data.remote.ListsRemoteSource
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList

class GetListDetailsUseCase(
    private val remoteSource: ListsRemoteSource,
) {
    suspend fun getList(listId: TraktId): CustomList {
        return CustomList.fromDto(remoteSource.getList(listId))
    }
}
