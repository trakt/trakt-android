package tv.trakt.trakt.core.summary.recap.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.summary.recap.SeasonRecapViewModel
import tv.trakt.trakt.core.summary.recap.usecases.GetSeasonRecapUseCase

internal val recapModule = module {
    factoryOf(::GetSeasonRecapUseCase)

    viewModel { (showId: TraktId) ->
        SeasonRecapViewModel(
            showId = showId,
            getRecapUseCase = get(),
            featureFlagsUseCase = get(),
            sessionManager = get(),
            dataChanges = get(),
            analytics = get(),
        )
    }
}
