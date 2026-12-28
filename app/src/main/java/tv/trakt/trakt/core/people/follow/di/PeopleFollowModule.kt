package tv.trakt.trakt.core.people.follow.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.core.people.follow.followed.FollowedPeopleViewModel
import tv.trakt.trakt.core.people.follow.model.FollowedPeopleSurface
import tv.trakt.trakt.core.people.follow.model.SuggestedPeopleSource
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleViewModel
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetSuggestedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase

internal val peopleFollowModule = module {
    singleOf(::FollowPersonUseCase)
    factoryOf(::GetFollowedPeopleUseCase)
    singleOf(::GetSuggestedPeopleUseCase)
    factoryOf(::ObserveFollowPeopleEnabledUseCase)

    viewModel { (surface: FollowedPeopleSurface) ->
        FollowedPeopleViewModel(
            surface = surface,
            getFollowedPeopleUseCase = get(),
            observeEnabledUseCase = get(),
            appLifecycleProvider = get(),
            analytics = get(),
            followPersonUseCase = get(),
            collapsingManager = get(),
        )
    }
    viewModel { (source: SuggestedPeopleSource) ->
        SuggestedPeopleViewModel(
            source = source,
            getSuggestedPeopleUseCase = get(),
            getFollowedPeopleUseCase = get(),
            observeEnabledUseCase = get(),
            appLifecycleProvider = get(),
            dataChanges = get(),
            followPersonUseCase = get(),
            collapsingManager = get(),
        )
    }
}
