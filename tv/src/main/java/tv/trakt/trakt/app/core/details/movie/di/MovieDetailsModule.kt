package tv.trakt.trakt.app.core.details.movie.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.details.movie.MovieDetailsViewModel
import tv.trakt.trakt.app.core.details.movie.delegates.MovieCollectionDelegate
import tv.trakt.trakt.app.core.details.movie.delegates.MovieUserRatingDelegate
import tv.trakt.trakt.app.core.details.movie.usecases.GetCastCrewUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetCommentsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetCustomListsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetExternalRatingsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetExtraVideosUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetMovieDetailsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetRelatedMoviesUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.ChangeWatchlistUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.GetCollectionUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.streamings.GetPlexUseCase
import tv.trakt.trakt.app.core.plex.usecase.DropPlaybackUseCase

internal val movieDetailsModule = module {
    factoryOf(::GetMovieDetailsUseCase)

    factoryOf(::GetExternalRatingsUseCase)

    factoryOf(::GetExtraVideosUseCase)

    factoryOf(::GetCastCrewUseCase)

    factoryOf(::GetRelatedMoviesUseCase)

    factoryOf(::GetCommentsUseCase)

    factoryOf(::GetCustomListsUseCase)

    factoryOf(::GetPlexUseCase)

    factoryOf(::DropPlaybackUseCase)

    factoryOf(::GetCollectionUseCase)

    factoryOf(::ChangeWatchlistUseCase)

    factoryOf(::ChangeHistoryUseCase)

    factoryOf(MovieCollectionDelegate::Factory)
    factoryOf(MovieUserRatingDelegate::Factory)
    viewModelOf(::MovieDetailsViewModel)
}
