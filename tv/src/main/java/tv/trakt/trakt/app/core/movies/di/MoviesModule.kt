package tv.trakt.trakt.app.core.movies.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.movies.features.anticipated.MoviesAnticipatedViewAllViewModel
import tv.trakt.trakt.app.core.movies.features.popular.MoviesPopularViewAllViewModel
import tv.trakt.trakt.app.core.movies.features.releases.MoviesReleasesViewAllViewModel
import tv.trakt.trakt.app.core.movies.features.trending.MoviesTrendingViewAllViewModel
import tv.trakt.trakt.app.core.movies.usecase.GetAnticipatedMoviesUseCase
import tv.trakt.trakt.app.core.movies.usecase.GetPopularMoviesUseCase
import tv.trakt.trakt.app.core.movies.usecase.GetRecommendedMoviesUseCase
import tv.trakt.trakt.app.core.movies.usecase.GetReleasesMoviesUseCase
import tv.trakt.trakt.app.core.movies.usecase.GetTrendingMoviesUseCase

internal val moviesModule = module {
    factoryOf(::GetTrendingMoviesUseCase)

    factoryOf(::GetPopularMoviesUseCase)

    factoryOf(::GetAnticipatedMoviesUseCase)

    factoryOf(::GetRecommendedMoviesUseCase)

    factoryOf(::GetReleasesMoviesUseCase)

    viewModelOf(::MoviesReleasesViewAllViewModel)

    viewModelOf(::MoviesTrendingViewAllViewModel)

    viewModelOf(::MoviesPopularViewAllViewModel)

    viewModelOf(::MoviesAnticipatedViewAllViewModel)
}
