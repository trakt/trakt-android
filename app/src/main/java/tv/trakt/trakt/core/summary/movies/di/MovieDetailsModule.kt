package tv.trakt.trakt.core.summary.movies.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.core.summary.movies.MovieDetailsViewModel
import tv.trakt.trakt.core.summary.movies.delegates.MovieProgressDelegate
import tv.trakt.trakt.core.summary.movies.delegates.MovieUserRatingDelegate
import tv.trakt.trakt.core.summary.movies.features.actors.MovieActorsViewModel
import tv.trakt.trakt.core.summary.movies.features.actors.usecases.GetMovieActorsUseCase
import tv.trakt.trakt.core.summary.movies.features.actors.usecases.GetMovieDirectorUseCase
import tv.trakt.trakt.core.summary.movies.features.context.more.MovieDetailsContextViewModel
import tv.trakt.trakt.core.summary.movies.features.extras.MovieExtrasViewModel
import tv.trakt.trakt.core.summary.movies.features.extras.usecases.GetMovieExtrasUseCase
import tv.trakt.trakt.core.summary.movies.features.info.MovieInfoViewModel
import tv.trakt.trakt.core.summary.movies.features.info.usecase.GetMovieCrewUseCase
import tv.trakt.trakt.core.summary.movies.features.info.usecase.GetMovieStatsUseCase
import tv.trakt.trakt.core.summary.movies.features.info.usecase.GetMovieStudiosUseCase
import tv.trakt.trakt.core.summary.movies.features.lists.MovieListsViewModel
import tv.trakt.trakt.core.summary.movies.features.lists.usecases.GetMovieListsUseCase
import tv.trakt.trakt.core.summary.movies.features.related.MovieRelatedViewModel
import tv.trakt.trakt.core.summary.movies.features.related.usecases.GetMovieRelatedUseCase
import tv.trakt.trakt.core.summary.movies.features.socials.GetMovieSocialsUseCase
import tv.trakt.trakt.core.summary.movies.features.streaming.MovieStreamingsViewModel
import tv.trakt.trakt.core.summary.movies.usecases.GetMovieDetailsUseCase
import tv.trakt.trakt.core.summary.movies.usecases.GetMovieRatingsUseCase
import tv.trakt.trakt.core.summary.usecases.GetParentalGuideUseCase

internal val movieDetailsModule = module {
    factoryOf(::GetMovieDetailsUseCase)
    factoryOf(::GetMovieRatingsUseCase)
    factoryOf(::GetMovieStudiosUseCase)
    factoryOf(::GetMovieStatsUseCase)
    factoryOf(::GetMovieExtrasUseCase)
    factoryOf(::GetMovieActorsUseCase)
    factoryOf(::GetMovieDirectorUseCase)
    factoryOf(::GetMovieCrewUseCase)
    factoryOf(::GetMovieRelatedUseCase)
    factoryOf(::GetMovieListsUseCase)
    factoryOf(::GetMovieSocialsUseCase)
    factoryOf(::GetParentalGuideUseCase)

    factoryOf(MovieProgressDelegate::Factory)
    factoryOf(MovieUserRatingDelegate::Factory)
    viewModelOf(::MovieDetailsViewModel)

    viewModel { (movie: Movie) ->
        MovieInfoViewModel(
            movie = movie,
            getStatsUseCase = get(),
            getStudiosUseCase = get(),
            getCrewUseCase = get(),
            getParentalGuideUseCase = get(),
        )
    }

    viewModel { (movie: Movie) ->
        MovieStreamingsViewModel(
            movie = movie,
            sessionManager = get(),
            getStreamingsUseCase = get(),
            getYouTubeSpecialUseCase = get(),
            collapsingManager = get(),
            analytics = get(),
        )
    }

    viewModel { (movie: Movie) ->
        MovieExtrasViewModel(
            movie = movie,
            getExtrasUseCase = get(),
            collapsingManager = get(),
        )
    }

    viewModel { (movie: Movie) ->
        MovieActorsViewModel(
            movie = movie,
            getActorsUseCase = get(),
            collapsingManager = get(),
        )
    }

    viewModel { (movie: Movie) ->
        MovieRelatedViewModel(
            movie = movie,
            getRelatedMoviesUseCase = get(),
            relatedModeUseCase = get(),
            analytics = get(),
            collectionStateProvider = get(),
            collapsingManager = get(),
        )
    }

    viewModel { (movie: Movie) ->
        MovieListsViewModel(
            movie = movie,
            getListsUseCase = get(),
            loadUserLikedListsUseCase = get(),
            collapsingManager = get(),
        )
    }

    viewModel { (movie: Movie) ->
        MovieDetailsContextViewModel(
            movie = movie,
            sessionManager = get(),
            getStreamingsUseCase = get(),
            analytics = get(),
        )
    }
}
