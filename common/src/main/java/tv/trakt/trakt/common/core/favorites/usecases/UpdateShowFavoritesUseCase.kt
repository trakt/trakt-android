package tv.trakt.trakt.common.core.favorites.usecases

import io.ktor.client.plugins.ResponseException
import tv.trakt.trakt.common.core.favorites.FavoriteItem
import tv.trakt.trakt.common.core.lists.usecases.ListItemLimitException
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.data.local.UserFavoritesLocalSource
import tv.trakt.trakt.common.data.remote.ShowsSyncRemoteSource
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId

open class UpdateShowFavoritesUseCase(
    private val remoteSource: ShowsSyncRemoteSource,
    private val userFavoritesLocalSource: UserFavoritesLocalSource,
    private val dataChanges: DataChanges,
) {
    open suspend fun addToFavorites(show: Show) {
        try {
            remoteSource.addToFavorites(
                showId = show.ids.trakt,
            )
        } catch (error: ResponseException) {
            throw ListItemLimitException.fromResponse(error) ?: error
        }

        userFavoritesLocalSource.addShows(
            shows = listOf(
                FavoriteItem.ShowItem(
                    rank = 0,
                    show = show,
                    listedAt = nowUtcInstant(),
                ),
            ),
        )
        dataChanges.notify(Kind.Favorites)
    }

    open suspend fun removeFromFavorites(showId: TraktId) {
        remoteSource.removeFromFavorites(
            showId = showId,
        )

        userFavoritesLocalSource.removeShows(setOf(showId))
        dataChanges.notify(Kind.Favorites)
    }
}
