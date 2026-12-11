package tv.trakt.trakt.core.offline.model

internal enum class OfflineActionType(
    val value: String,
    val domain: OfflineActionDomain,
) {
    HistoryAdd("history:add", OfflineActionDomain.History),
    HistoryRemove("history:remove", OfflineActionDomain.History),
    WatchlistAdd("watchlist:add", OfflineActionDomain.Watchlist),
    WatchlistRemove("watchlist:remove", OfflineActionDomain.Watchlist),
    RatingAdd("rating:add", OfflineActionDomain.Rating),
    RatingRemove("rating:remove", OfflineActionDomain.Rating),
    FavoritesAdd("favorites:add", OfflineActionDomain.Favorites),
    FavoritesRemove("favorites:remove", OfflineActionDomain.Favorites),
}

internal enum class OfflineActionDomain {
    History,
    Watchlist,
    Rating,
    Favorites,
}
