package tv.trakt.trakt.core.sync.usecases

import tv.trakt.trakt.common.core.favorites.usecases.UpdateShowFavoritesUseCase
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.data.local.UserFavoritesLocalSource
import tv.trakt.trakt.common.data.remote.ShowsSyncRemoteSource
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.offline.OfflineActionsExecutor
import tv.trakt.trakt.core.offline.model.OfflineAction

/**
 * Phone binding of [UpdateShowFavoritesUseCase]: without a connection the change is saved to the
 * offline queue.
 */
internal class QueueableShowFavoritesUseCase(
    remoteSource: ShowsSyncRemoteSource,
    userFavoritesLocalSource: UserFavoritesLocalSource,
    dataChanges: DataChanges,
    private val offlineActions: OfflineActionsExecutor,
) : UpdateShowFavoritesUseCase(remoteSource, userFavoritesLocalSource, dataChanges) {
    override suspend fun addToFavorites(show: Show) {
        offlineActions.execute(OfflineAction.AddShowToFavorites(show)) {
            super.addToFavorites(show)
        }
    }

    override suspend fun removeFromFavorites(showId: TraktId) {
        offlineActions.execute(OfflineAction.RemoveShowFromFavorites(showId)) {
            super.removeFromFavorites(showId)
        }
    }
}
