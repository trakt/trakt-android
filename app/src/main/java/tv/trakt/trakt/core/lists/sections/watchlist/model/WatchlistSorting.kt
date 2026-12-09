package tv.trakt.trakt.core.lists.sections.watchlist.model

import tv.trakt.trakt.common.core.lists.model.WatchlistItem
import tv.trakt.trakt.common.model.sorting.SortOrder.Asc
import tv.trakt.trakt.common.model.sorting.SortOrder.Desc
import tv.trakt.trakt.common.model.sorting.SortType.Added
import tv.trakt.trakt.common.model.sorting.SortType.ForYou
import tv.trakt.trakt.common.model.sorting.SortType.Rank
import tv.trakt.trakt.common.model.sorting.SortType.Rating
import tv.trakt.trakt.common.model.sorting.SortType.Released
import tv.trakt.trakt.common.model.sorting.SortType.Runtime
import tv.trakt.trakt.common.model.sorting.SortType.Title
import tv.trakt.trakt.common.model.sorting.SortType.UserRating
import tv.trakt.trakt.common.model.sorting.Sorting

internal fun getWatchlistSorting(sort: Sorting?): Comparator<WatchlistItem> {
    if (sort == null) {
        // Defaults to recently added.
        return compareByDescending { it.listedAt }
    }
    return when (sort.type) {
        Rank -> {
            when (sort.order) {
                Asc -> compareBy { it.rank }
                Desc -> compareByDescending { it.rank }
            }
        }

        Added -> {
            when (sort.order) {
                Asc -> compareBy<WatchlistItem> { it.listedAt }
                Desc -> compareByDescending { it.listedAt }
            }.thenBy { it.rank }
        }

        Runtime -> {
            when (sort.order) {
                Asc -> compareBy { it.totalRuntime }
                Desc -> compareByDescending { it.totalRuntime }
            }
        }

        Released -> {
            when (sort.order) {
                Asc -> compareBy { it.released }
                Desc -> compareByDescending { it.released }
            }
        }

        Rating -> {
            when (sort.order) {
                Asc -> compareBy { it.rating.rating }
                Desc -> compareByDescending { it.rating.rating }
            }
        }

        UserRating -> {
            when (sort.order) {
                Asc -> compareBy { it.userRating?.rating }
                Desc -> compareByDescending { it.userRating?.rating }
            }
        }

        Title -> {
            when (sort.order) {
                Asc -> compareBy { it.titleNormalized }
                Desc -> compareByDescending { it.titleNormalized }
            }
        }

        ForYou -> {
            Comparator { _, _ -> 0 }
        }
    }
}
