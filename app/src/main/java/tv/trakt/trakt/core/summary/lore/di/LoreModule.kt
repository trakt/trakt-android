package tv.trakt.trakt.core.summary.lore.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.summary.lore.MediaLoreViewModel
import tv.trakt.trakt.core.summary.lore.usecases.GetLoreMenuMediaUseCase
import tv.trakt.trakt.core.summary.lore.usecases.GetLoreWatchedUseCase
import tv.trakt.trakt.core.summary.lore.usecases.GetMediaLoreUseCase

internal val loreModule = module {
    factoryOf(::GetMediaLoreUseCase)
    factoryOf(::GetLoreWatchedUseCase)
    factoryOf(::GetLoreMenuMediaUseCase)

    viewModel { (mediaType: MediaType, mediaId: TraktId) ->
        MediaLoreViewModel(
            mediaType = mediaType,
            mediaId = mediaId,
            getLoreUseCase = get(),
            getWatchedUseCase = get(),
            getMenuMediaUseCase = get(),
            getRecapUseCase = get(),
            collectionStateProvider = get(),
            featureFlagsUseCase = get(),
            sessionManager = get(),
            dataChanges = get(),
            analytics = get(),
        )
    }
}
