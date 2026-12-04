package tv.trakt.trakt.core.summary.awards.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.summary.awards.AwardsViewModel
import tv.trakt.trakt.core.summary.awards.usecases.GetAwardsUseCase

internal val awardsModule = module {
    factoryOf(::GetAwardsUseCase)

    viewModel { (mediaType: MediaType, mediaId: TraktId) ->
        AwardsViewModel(
            mediaType = mediaType,
            mediaId = mediaId,
            getAwardsUseCase = get(),
            featureFlagsUseCase = get(),
            analytics = get(),
        )
    }
}
