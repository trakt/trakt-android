package tv.trakt.trakt.app.core.lists.di

import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.lists.ListsViewModel
import tv.trakt.trakt.app.core.lists.details.media.MediaWatchlistViewModel
import tv.trakt.trakt.app.core.lists.details.movies.MoviesWatchlistViewModel
import tv.trakt.trakt.app.core.lists.details.personal.PersonalListViewModel
import tv.trakt.trakt.app.core.lists.details.personal.usecases.GetPersonalListItemsUseCase
import tv.trakt.trakt.app.core.lists.details.shows.ShowsWatchlistViewModel
import tv.trakt.trakt.app.core.lists.details.smart.SmartListViewModel
import tv.trakt.trakt.app.core.lists.details.smart.usecases.GetSmartListItemsUseCase
import tv.trakt.trakt.app.core.lists.usecases.GetListSortRatingsUseCase
import tv.trakt.trakt.app.core.lists.usecases.GetListsLikedUseCase
import tv.trakt.trakt.app.core.lists.usecases.GetListsMediaWatchlistUseCase
import tv.trakt.trakt.app.core.lists.usecases.GetListsMoviesWatchlistUseCase
import tv.trakt.trakt.app.core.lists.usecases.GetListsPersonalUseCase
import tv.trakt.trakt.app.core.lists.usecases.GetListsShowsWatchlistUseCase
import tv.trakt.trakt.app.core.lists.usecases.GetListsSmartUseCase
import tv.trakt.trakt.app.core.lists.usecases.liked.AddLikedListUseCase
import tv.trakt.trakt.app.core.lists.usecases.liked.RemoveLikedListUseCase

internal val listsModule = module {

    factoryOf(::GetListsMediaWatchlistUseCase)

    factoryOf(::GetListsShowsWatchlistUseCase)

    factoryOf(::GetListsMoviesWatchlistUseCase)

    factoryOf(::GetListSortRatingsUseCase)
    factoryOf(::GetListsSmartUseCase)
    factoryOf(::GetSmartListItemsUseCase)

    factoryOf(::GetListsPersonalUseCase)

    factoryOf(::GetListsLikedUseCase)

    factoryOf(::GetPersonalListItemsUseCase)

    factoryOf(::AddLikedListUseCase)

    factoryOf(::RemoveLikedListUseCase)

    viewModelOf(::ListsViewModel)

    viewModelOf(::MediaWatchlistViewModel)

    viewModelOf(::MoviesWatchlistViewModel)

    viewModelOf(::ShowsWatchlistViewModel)

    viewModelOf(::SmartListViewModel)

    viewModelOf(::PersonalListViewModel)
}
