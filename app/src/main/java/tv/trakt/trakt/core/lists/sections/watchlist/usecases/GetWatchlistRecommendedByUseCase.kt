package tv.trakt.trakt.core.lists.sections.watchlist.usecases

import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.lists.model.WatchlistItem
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.model.RecommendedBy
import tv.trakt.trakt.common.networking.api.v3.V3SocialApi
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendedByItemsRequest

private const val MAX_ITEMS_PER_REQUEST = 100

internal class GetWatchlistRecommendedByUseCase(
    private val remoteSource: V3SocialApi,
    private val sessionManager: SessionManager,
) {
    /**
     * @return People who shared each item, keyed by [WatchlistItem.key]. Items nobody shared are left out.
     */
    suspend fun getRecommendedBy(items: List<WatchlistItem>): Map<String, RecommendedBy> {
        if (items.isEmpty() || !sessionManager.isAuthenticated()) {
            return emptyMap()
        }

        val keys = items.associate { (it.type.value to it.id.value) to it.key }

        return items
            .map { V3RecommendedByItemsRequest.Item(type = it.type.value, id = it.id.value) }
            .chunked(MAX_ITEMS_PER_REQUEST)
            .asyncMap { remoteSource.postRecommendedByItems(V3RecommendedByItemsRequest(items = it)) }
            .flatMap { it.items }
            .filter { it.users.isNotEmpty() }
            .mapNotNull { item ->
                keys[item.type to item.id]?.let { it to RecommendedBy.fromDto(item) }
            }
            .toMap()
    }
}
