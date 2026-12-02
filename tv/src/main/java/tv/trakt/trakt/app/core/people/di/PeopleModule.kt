package tv.trakt.trakt.app.core.people.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.people.PersonDetailsViewModel
import tv.trakt.trakt.app.core.people.usecases.GetPersonCreditsUseCase
import tv.trakt.trakt.app.core.people.usecases.GetPersonUseCase

internal val personDetailsModule = module {

    factoryOf(::GetPersonUseCase)

    factoryOf(::GetPersonCreditsUseCase)

    viewModelOf(::PersonDetailsViewModel)
}
