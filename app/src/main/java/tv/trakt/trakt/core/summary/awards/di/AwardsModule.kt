package tv.trakt.trakt.core.summary.awards.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.core.summary.awards.AwardsViewModel
import tv.trakt.trakt.core.summary.awards.model.AwardsTarget
import tv.trakt.trakt.core.summary.awards.usecases.GetAwardsUseCase

internal val awardsModule = module {
    factoryOf(::GetAwardsUseCase)

    viewModel { (target: AwardsTarget) ->
        AwardsViewModel(
            target = target,
            getAwardsUseCase = get(),
            featureFlagsUseCase = get(),
            analytics = get(),
        )
    }
}
