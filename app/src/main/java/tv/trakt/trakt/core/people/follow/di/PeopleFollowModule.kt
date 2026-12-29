package tv.trakt.trakt.core.people.follow.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetSuggestedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase

internal val peopleFollowModule = module {
    singleOf(::FollowPersonUseCase)
    factoryOf(::GetFollowedPeopleUseCase)
    singleOf(::GetSuggestedPeopleUseCase)
    factoryOf(::ObserveFollowPeopleEnabledUseCase)
}
