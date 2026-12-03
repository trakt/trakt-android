package tv.trakt.trakt.app.core.details.lists.details.media.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.details.lists.details.media.CustomListMediaViewModel
import tv.trakt.trakt.app.core.details.lists.details.media.usecases.GetListItemsUseCase

internal val customListMediaModule = module {

    factoryOf(::GetListItemsUseCase)

    viewModelOf(::CustomListMediaViewModel)
}
