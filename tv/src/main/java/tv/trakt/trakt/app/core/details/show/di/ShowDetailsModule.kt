package tv.trakt.trakt.app.core.details.show.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.details.show.ShowDetailsViewModel
import tv.trakt.trakt.app.core.details.show.delegates.ShowCollectionDelegate
import tv.trakt.trakt.app.core.details.show.delegates.ShowUserRatingDelegate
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

    factoryOf(ShowCollectionDelegate::Factory)
    factoryOf(ShowUserRatingDelegate::Factory)
    viewModelOf(::ShowDetailsViewModel)
}
