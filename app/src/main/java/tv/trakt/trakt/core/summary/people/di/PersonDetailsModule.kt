package tv.trakt.trakt.core.summary.people.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.core.people.usecases.GetPersonShowEpisodesUseCase
import tv.trakt.trakt.core.summary.people.PersonDetailsViewModel
import tv.trakt.trakt.core.summary.people.all.AllPersonCreditsViewModel
import tv.trakt.trakt.core.summary.people.episodes.PersonEpisodesTarget
import tv.trakt.trakt.core.summary.people.episodes.PersonEpisodesViewModel

internal val personDetailsModule = module {
    viewModelOf(::PersonDetailsViewModel)
    viewModelOf(::AllPersonCreditsViewModel)
    factoryOf(::GetPersonShowEpisodesUseCase)
    viewModel { (target: PersonEpisodesTarget) ->
        PersonEpisodesViewModel(
            target = target,
            getPersonShowEpisodesUseCase = get(),
            collectionStateProvider = get(),
            analytics = get(),
        )
    }
}
