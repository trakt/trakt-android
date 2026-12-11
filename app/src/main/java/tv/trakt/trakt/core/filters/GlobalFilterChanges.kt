package tv.trakt.trakt.core.filters

import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.common.model.lists.ParentalGuideCategory

internal data class GlobalFilterChange(
    val key: String,
    val set: Boolean,
)

private val filterKeys: List<Pair<String, (GlobalFilter) -> Any?>> = listOf(
    "genres" to GlobalFilter::genresParam,
    "years" to GlobalFilter::years,
    "runtimes" to GlobalFilter::runtime,
    "watchnow" to GlobalFilter::watchnowParam,
    "certifications" to GlobalFilter::certificationsParam,
    "countries" to GlobalFilter::countriesParam,
    "statuses" to GlobalFilter::statusesParam,
    "ignore_watched" to GlobalFilter::hideWatched,
    "ignore_watchlisted" to GlobalFilter::hideWatchlist,
) + RatingSource.entries.map { source ->
    source.apiKey to { filter: GlobalFilter -> filter.ratingRange(source) }
} + ParentalGuideCategory.entries.map { category ->
    category.apiKey to { filter: GlobalFilter -> filter.parentalRange(category) }
}

internal fun GlobalFilter.changesFrom(previous: GlobalFilter): List<GlobalFilterChange> {
    return filterKeys
        .filter { (_, selector) -> selector(this) != selector(previous) }
        .map { (key, selector) -> GlobalFilterChange(key = key, set = selector(this).hasValue()) }
        .distinctBy { it.key }
}

private fun Any?.hasValue(): Boolean {
    return when (this) {
        null -> false
        is Boolean -> this
        is Collection<*> -> isNotEmpty()
        else -> true
    }
}
