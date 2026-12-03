package tv.trakt.trakt.app.core.profile.di

import androidx.lifecycle.SavedStateHandle
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.app.core.profile.ProfileViewModel
import tv.trakt.trakt.app.core.profile.sections.favorites.ProfileFavoritesViewModel
import tv.trakt.trakt.app.core.profile.sections.favorites.usecases.GetFavoriteMoviesUseCase
import tv.trakt.trakt.app.core.profile.sections.favorites.usecases.GetFavoriteShowsUseCase
import tv.trakt.trakt.app.core.profile.sections.favorites.viewall.ProfileFavoritesViewAllViewModel
import tv.trakt.trakt.app.core.profile.sections.history.ProfileHistoryViewModel
import tv.trakt.trakt.app.core.profile.sections.history.usecases.GetProfileHistoryUseCase
import tv.trakt.trakt.app.core.profile.sections.history.usecases.SyncProfileHistoryUseCase
import tv.trakt.trakt.app.core.profile.sections.history.viewall.ProfileHistoryViewAllViewModel
import tv.trakt.trakt.app.core.profile.sections.library.ProfileLibraryViewModel
import tv.trakt.trakt.app.core.profile.sections.library.usecases.GetProfileLibraryUseCase
import tv.trakt.trakt.app.core.profile.sections.library.viewall.ProfileLibraryViewAllViewModel
import tv.trakt.trakt.app.core.profile.usecases.LogoutProfileUseCase
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserLikedListsUseCase
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase

internal val profileModule = module {
    factory {
        LogoutProfileUseCase(
            appContext = androidApplication(),
            apiClients = get(named("apiClients")),
            sessionManager = get(),
            tokenProvider = get(),
            analytics = get(),
            showsSyncLocalSource = get(),
            moviesSyncLocalSource = get(),
            episodesSyncLocalSource = get(),
            userProgressLocalSource = get(),
            userRatingsLocalSource = get(),
            userFavoritesLocalSource = get(),
        )
    }

    factoryOf(::GetProfileHistoryUseCase)

    factoryOf(::GetProfileLibraryUseCase)

    factoryOf(::SyncProfileHistoryUseCase)

    factoryOf(::GetFavoriteShowsUseCase)

    factoryOf(::GetFavoriteMoviesUseCase)

    factoryOf(::LoadUserLikedListsUseCase)

    factoryOf(::LoadUserWatchlistUseCase)
    factoryOf(::LoadUserProgressUseCase)
    factoryOf(::LoadUserRatingsUseCase)

    viewModel { (_: SavedStateHandle) ->
        ProfileViewModel(
            sessionManager = get(),
            logoutUseCase = get(),
        )
    }

    viewModelOf(::ProfileHistoryViewModel)

    viewModelOf(::ProfileHistoryViewAllViewModel)

    viewModelOf(::ProfileFavoritesViewModel)

    viewModelOf(::ProfileFavoritesViewAllViewModel)

    viewModelOf(::ProfileLibraryViewModel)

    viewModelOf(::ProfileLibraryViewAllViewModel)
}
