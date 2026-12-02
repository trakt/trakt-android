package tv.trakt.trakt.app.core.home.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.home.HomeViewModel
import tv.trakt.trakt.app.core.home.sections.history.HomeHistoryViewModel
import tv.trakt.trakt.app.core.home.sections.recommended.HomeRecommendedViewModel
import tv.trakt.trakt.app.core.home.sections.recommended.viewall.RecommendedViewAllViewModel
import tv.trakt.trakt.app.core.home.sections.shows.upcoming.HomeUpcomingViewModel
import tv.trakt.trakt.app.core.home.sections.shows.upcoming.usecases.GetUpcomingUseCase
import tv.trakt.trakt.app.core.home.sections.shows.upnext.HomeUpNextViewModel
import tv.trakt.trakt.app.core.home.sections.shows.upnext.usecases.GetMoviesUpNextUseCase
import tv.trakt.trakt.app.core.home.sections.shows.upnext.usecases.GetShowsUpNextUseCase
import tv.trakt.trakt.app.core.home.sections.shows.upnext.viewall.UpNextViewAllViewModel
import tv.trakt.trakt.app.core.home.sections.social.HomeSocialViewModel
import tv.trakt.trakt.app.core.home.sections.social.usecases.GetSocialActivityUseCase
import tv.trakt.trakt.app.core.home.sections.social.viewall.SocialViewAllViewModel
import tv.trakt.trakt.app.core.home.sections.startwatching.HomeWatchlistViewModel
import tv.trakt.trakt.app.core.home.sections.startwatching.usecases.GetHomeMoviesWatchlistItemsUseCase
import tv.trakt.trakt.app.core.home.sections.startwatching.usecases.GetHomeShowsWatchlistItemsUseCase
import tv.trakt.trakt.app.core.home.sections.startwatching.viewall.WatchlistViewAllViewModel

internal val homeModule = module {
    factoryOf(::GetHomeMoviesWatchlistItemsUseCase)

    factoryOf(::GetHomeShowsWatchlistItemsUseCase)

    factoryOf(::GetUpcomingUseCase)

    factoryOf(::GetShowsUpNextUseCase)

    factoryOf(::GetMoviesUpNextUseCase)

    factoryOf(::GetSocialActivityUseCase)

    viewModelOf(::HomeViewModel)

    viewModelOf(::HomeWatchlistViewModel)

    viewModelOf(::HomeUpcomingViewModel)

    viewModelOf(::HomeUpNextViewModel)

    viewModelOf(::HomeSocialViewModel)

    viewModelOf(::UpNextViewAllViewModel)

    viewModelOf(::WatchlistViewAllViewModel)

    viewModelOf(::SocialViewAllViewModel)

    viewModelOf(::HomeHistoryViewModel)

    viewModelOf(::HomeRecommendedViewModel)

    viewModelOf(::RecommendedViewAllViewModel)
}
