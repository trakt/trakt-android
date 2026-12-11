package tv.trakt.trakt.ui.theme.model

import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import java.time.LocalDate

private val BestOfRatings = 75 to 100

internal data class SeasonalListParams(
    val theme: String?,
    val filters: GlobalFilter,
)

internal data class SeasonalListRequest(
    val section: DiscoverSection,
    val filters: GlobalFilter,
    val today: LocalDate,
)

internal fun SeasonalTheme?.toListParams(request: SeasonalListRequest): SeasonalListParams {
    return when (this) {
        null -> {
            SeasonalListParams(theme = null, filters = request.filters)
        }
        SeasonalTheme.NewYear -> {
            SeasonalListParams(theme = null, filters = newYearFilters(request))
        }
        SeasonalTheme.Halloween, SeasonalTheme.Christmas -> {
            SeasonalListParams(
                theme = remoteValue,
                filters = GlobalFilter(mode = request.filters.mode),
            )
        }
    }
}

internal fun SeasonalTheme.upcomingYear(today: LocalDate): Int {
    return seasonYear(today) + 1
}

private fun newYearFilters(request: SeasonalListRequest): GlobalFilter {
    val upcomingYear = SeasonalTheme.NewYear.upcomingYear(request.today)

    return when (request.section) {
        DiscoverSection.Anticipated -> {
            GlobalFilter(
                mode = request.filters.mode,
                years = upcomingYear to upcomingYear,
            )
        }
        else -> {
            GlobalFilter(
                mode = request.filters.mode,
                years = (upcomingYear - 1) to (upcomingYear - 1),
                rating = BestOfRatings,
            )
        }
    }
}
