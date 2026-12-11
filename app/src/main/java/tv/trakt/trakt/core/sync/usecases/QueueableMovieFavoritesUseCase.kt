package tv.trakt.trakt.core.sync.usecases

import tv.trakt.trakt.common.core.favorites.usecases.UpdateMovieFavoritesUseCase
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.data.local.UserFavoritesLocalSource
import tv.trakt.trakt.common.data.remote.MoviesSyncRemoteSource
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.offline.OfflineActionsExecutor
import tv.trakt.trakt.core.offline.model.OfflineAction

/**
 * Phone binding of [UpdateMovieFavoritesUseCase]: without a connection the change is saved to the
 * offline queue.
 */
internal class QueueableMovieFavoritesUseCase(
    remoteSource: MoviesSyncRemoteSource,
    userFavoritesLocalSource: UserFavoritesLocalSource,
    dataChanges: DataChanges,
    private val offlineActions: OfflineActionsExecutor,
) : UpdateMovieFavoritesUseCase(remoteSource, userFavoritesLocalSource, dataChanges) {
    override suspend fun addToFavorites(
        movie: Movie,
        origin: ChangeOrigin?,
    ) {
        offlineActions.execute(OfflineAction.AddMovieToFavorites(movie)) {
            super.addToFavorites(movie, origin)
        }
    }

    override suspend fun removeFromFavorites(
        movieId: TraktId,
        origin: ChangeOrigin?,
    ) {
        offlineActions.execute(OfflineAction.RemoveMovieFromFavorites(movieId)) {
            super.removeFromFavorites(movieId, origin)
        }
    }
}
