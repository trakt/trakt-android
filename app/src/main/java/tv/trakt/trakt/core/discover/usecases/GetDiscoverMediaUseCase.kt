package tv.trakt.trakt.core.discover.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.data.remote.MediaRemoteSource
import tv.trakt.trakt.common.model.discover.DiscoverItem
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.discover.DiscoverSection.Anticipated
import tv.trakt.trakt.common.model.discover.DiscoverSection.Popular
import tv.trakt.trakt.common.model.discover.DiscoverSection.Recommended
import tv.trakt.trakt.common.model.discover.DiscoverSection.Trending
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.core.discover.DiscoverConfig.DEFAULT_SECTION_LIMIT
import tv.trakt.trakt.core.discover.data.local.media.DiscoverMediaLocalSource
import tv.trakt.trakt.core.home.sections.recommended.usecase.media.GetRecommendedMediaUseCase
import tv.trakt.trakt.core.settings.usecases.SeasonalThemeUseCase

internal class GetDiscoverMediaUseCase(
    private val remoteSource: MediaRemoteSource,
    private val localMediaSource: DiscoverMediaLocalSource,
    private val localShowSource: ShowLocalSource,
    private val localMovieSource: MovieLocalSource,
    private val getRecommendedMediaUseCase: GetRecommendedMediaUseCase,
    private val seasonalThemeUseCase: SeasonalThemeUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    suspend fun getLocalMedia(section: DiscoverSection): ImmutableList<DiscoverItem> {
        if (section == Recommended) {
            return getRecommendedMediaUseCase.getLocalMedia().toDiscoverItems()
        }

        return localMediaSource.getItems(section)
            .toImmutableList()
            .also { upsertMedia(it) }
    }

    suspend fun getMedia(
        section: DiscoverSection,
        page: Int = 1,
        limit: Int = DEFAULT_SECTION_LIMIT,
        skipLocal: Boolean = false,
        filters: GlobalFilter,
    ): ImmutableList<DiscoverItem> {
        if (section == Recommended) {
            return getRecommendedMedia(page = page, limit = limit, skipLocal = skipLocal, filters = filters)
        }
        val seasonal = seasonalThemeUseCase.listParams(section = section, filters = filters)
        val items = when (section) {
            Trending -> {
                remoteSource.getTrending(page = page, limit = limit, filters = seasonal.filters, theme = seasonal.theme)
                    .mapNotNull { DiscoverItem.fromDto(it) }
            }

            Popular -> {
                remoteSource.getPopular(page = page, limit = limit, filters = seasonal.filters, theme = seasonal.theme)
                    .mapIndexed { index, dto -> DiscoverItem.fromDto(dto = dto, rank = index + 1) }
            }

            Anticipated -> {
                remoteSource.getAnticipated(
                    page = page,
                    limit = limit,
                    filters = seasonal.filters,
                    theme = seasonal.theme,
                )
                    .mapNotNull { DiscoverItem.fromDto(it) }
            }

            Recommended -> {
                error("Recommended is loaded through GetRecommendedMediaUseCase")
            }
        }.localized().toImmutableList()

        if (!skipLocal) {
            localMediaSource.setItems(
                section = section,
                items = items.take(DEFAULT_SECTION_LIMIT),
            )
        }
        upsertMedia(items)

        return items
    }

    private suspend fun getRecommendedMedia(
        page: Int,
        limit: Int,
        skipLocal: Boolean,
        filters: GlobalFilter,
    ): ImmutableList<DiscoverItem> {
        // Recommendations are not paginated.
        if (page > 1) {
            return persistentListOf()
        }

        return getRecommendedMediaUseCase.getMedia(
            limit = limit,
            skipLocal = skipLocal,
            filters = filters,
        ).toDiscoverItems()
    }

    private suspend fun List<DiscoverItem>.localized(): List<DiscoverItem> {
        val titles = getLocalizedTitlesUseCase.getTitles(
            movieIds = filterIsInstance<DiscoverItem.MovieItem>().map { it.movie.ids.trakt },
            showIds = filterIsInstance<DiscoverItem.ShowItem>().map { it.show.ids.trakt },
        )
        return map(titles::discoverItem)
    }

    private suspend fun upsertMedia(items: List<DiscoverItem>) {
        localShowSource.upsertShows(
            items.filterIsInstance<DiscoverItem.ShowItem>().map { it.show },
        )
        localMovieSource.upsertMovies(
            items.filterIsInstance<DiscoverItem.MovieItem>().map { it.movie },
        )
    }
}

private fun List<RecommendedItem>.toDiscoverItems(): ImmutableList<DiscoverItem> {
    return map {
        when (it) {
            is RecommendedItem.ShowItem -> DiscoverItem.ShowItem(show = it.show, sources = it.sources)
            is RecommendedItem.MovieItem -> DiscoverItem.MovieItem(movie = it.movie, sources = it.sources)
        }
    }.toImmutableList()
}
