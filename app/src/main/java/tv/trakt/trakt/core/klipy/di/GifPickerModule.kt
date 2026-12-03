package tv.trakt.trakt.core.klipy.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.core.klipy.GifPickerSource
import tv.trakt.trakt.core.klipy.GifPickerViewModel
import tv.trakt.trakt.core.klipy.usecases.GetGifsUseCase

val gifPickerModule = module {
    factoryOf(::GetGifsUseCase)

    viewModel { (defaultQuery: String?, source: GifPickerSource) ->
        GifPickerViewModel(
            defaultQuery = defaultQuery,
            source = source,
            getGifsUseCase = get(),
            sessionManager = get(),
            analytics = get(),
        )
    }
}
