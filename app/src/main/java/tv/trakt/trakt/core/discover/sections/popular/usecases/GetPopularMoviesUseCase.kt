package tv.trakt.trakt.core.discover.sections.popular.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.PopularMoviesLocalSource
import tv.trakt.trakt.common.data.remote.MoviesRemoteSource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.discover.DiscoverItem
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.core.discover.DiscoverConfig
import tv.trakt.trakt.core.settings.usecases.SeasonalThemeUseCase

internal class GetPopularMoviesUseCase(
    private val remoteSource: MoviesRemoteSource,
    private val localPopularSource: PopularMoviesLocalSource,
    private val localMovieSource: MovieLocalSource,
    private val seasonalThemeUseCase: SeasonalThemeUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    suspend fun getLocalMovies(): ImmutableList<DiscoverItem.MovieItem> {
        return localPopularSource.getMovies()
            .toImmutableList()
            .also {
                localMovieSource.upsertMovies(
                    it.asyncMap { item -> item.movie },
                )
            }
    }

    suspend fun getMovies(
        limit: Int = DiscoverConfig.DEFAULT_SECTION_LIMIT,
        page: Int = 1,
        skipLocal: Boolean = false,
        filters: GlobalFilter,
    ): ImmutableList<DiscoverItem.MovieItem> {
        val seasonal = seasonalThemeUseCase.listParams(section = DiscoverSection.Popular, filters = filters)

        return remoteSource.getPopular(
            page = page,
            limit = limit,
            theme = seasonal.theme,
            filters = seasonal.filters,
        )
            .mapIndexed { index, movieDto ->
                DiscoverItem.MovieItem(
                    movie = Movie.fromDto(movieDto),
                    count = index + 1,
                )
            }
            .localized()
            .toImmutableList()
            .also { movies ->
                if (!skipLocal) {
                    localPopularSource.setMovies(
                        movies = movies.take(DiscoverConfig.DEFAULT_SECTION_LIMIT),
                    )
                }

                localMovieSource.upsertMovies(
                    movies.asyncMap { item -> item.movie },
                )
            }
    }

    private suspend fun List<DiscoverItem.MovieItem>.localized(): List<DiscoverItem.MovieItem> {
        return getLocalizedTitlesUseCase.localizeMovies(
            items = this,
            movie = { it.movie },
            update = { item, movie -> item.copy(movie = movie) },
        )
    }
}
