package tv.trakt.trakt.app.core.shows.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.shows.features.anticipated.ShowsAnticipatedViewAllViewModel
import tv.trakt.trakt.app.core.shows.features.popular.ShowsPopularViewAllViewModel
import tv.trakt.trakt.app.core.shows.features.releases.ShowsReleasesViewAllViewModel
import tv.trakt.trakt.app.core.shows.features.trending.ShowsTrendingViewAllViewModel
import tv.trakt.trakt.app.core.shows.usecase.GetAnticipatedShowsUseCase
import tv.trakt.trakt.app.core.shows.usecase.GetPopularShowsUseCase
import tv.trakt.trakt.app.core.shows.usecase.GetRecommendedShowsUseCase
import tv.trakt.trakt.app.core.shows.usecase.GetReleasesShowsUseCase
import tv.trakt.trakt.app.core.shows.usecase.GetTrendingShowsUseCase

internal val showsModule = module {
    factoryOf(::GetTrendingShowsUseCase)

    factoryOf(::GetPopularShowsUseCase)

    factoryOf(::GetAnticipatedShowsUseCase)

    factoryOf(::GetRecommendedShowsUseCase)

    factoryOf(::GetReleasesShowsUseCase)

    viewModelOf(::ShowsReleasesViewAllViewModel)

    viewModelOf(::ShowsTrendingViewAllViewModel)

    viewModelOf(::ShowsPopularViewAllViewModel)

    viewModelOf(::ShowsAnticipatedViewAllViewModel)
}
