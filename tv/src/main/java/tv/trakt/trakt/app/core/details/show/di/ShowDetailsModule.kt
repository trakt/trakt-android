package tv.trakt.trakt.app.core.details.show.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.app.core.details.show.ShowDetailsViewModel
import tv.trakt.trakt.app.core.details.show.usecases.GetCastCrewUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetCommentsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetCustomListsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetExternalRatingsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetExtraVideosUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetRelatedShowsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetShowDetailsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetShowSeasonsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.app.core.details.show.usecases.collection.ChangeWatchlistUseCase
import tv.trakt.trakt.app.core.details.show.usecases.collection.GetCollectionUseCase
import tv.trakt.trakt.app.core.details.show.usecases.streamings.GetPlexUseCase

internal val showDetailsModule = module {
    factoryOf(::GetShowDetailsUseCase)
    factoryOf(::GetExternalRatingsUseCase)

    factoryOf(::GetExtraVideosUseCase)

    factoryOf(::GetCastCrewUseCase)

    factoryOf(::GetRelatedShowsUseCase)

    factoryOf(::GetCommentsUseCase)

    factoryOf(::GetCustomListsUseCase)

    factoryOf(::GetPlexUseCase)

    factoryOf(::GetCollectionUseCase)

    factoryOf(::ChangeWatchlistUseCase)

    factoryOf(::ChangeHistoryUseCase)

    factoryOf(::GetShowSeasonsUseCase)

    viewModel {
        ShowDetailsViewModel(
            savedStateHandle = get(),
            getDetailsUseCase = get(),
            getLocalizedTitlesUseCase = get(),
            getExternalRatingsUseCase = get(),
            getExtraVideosUseCase = get(),
            getCastCrewUseCase = get(),
            getRelatedShowsUseCase = get(),
            getCommentsUseCase = get(),
            getListsUseCase = get(),
            getStreamingsUseCase = get(),
            getPlexUseCase = get(),
            getCollectionUseCase = get(),
            getSeasonsUseCase = get(),
            watchlistUseCase = get(),
            getUserRatingUseCase = get(),
            changeRatingUseCase = get(),
            isWatchedUseCase = get(),
            isFavoriteUseCase = get(),
            changeFavoriteUseCase = get(),
            historyUseCase = get(),
            dataChanges = get(),
            sessionManager = get(),
            tutorialsManager = get(),
            loadUserProgressUseCase = get(),
            loadUserWatchlistUseCase = get(),
        )
    }
}
