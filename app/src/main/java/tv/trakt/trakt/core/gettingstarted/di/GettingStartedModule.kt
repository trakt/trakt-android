package tv.trakt.trakt.core.gettingstarted.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.core.gettingstarted.GettingStartedViewModel
import tv.trakt.trakt.core.gettingstarted.domain.GettingStartedRecordUseCase
import tv.trakt.trakt.core.gettingstarted.domain.LoadGettingStartedSignalsUseCase
import tv.trakt.trakt.core.gettingstarted.domain.SyncGettingStartedUseCase

internal val gettingStartedModule = module {
    factoryOf(::LoadGettingStartedSignalsUseCase)
    factoryOf(::GettingStartedRecordUseCase)
    factoryOf(::SyncGettingStartedUseCase)
    viewModelOf(::GettingStartedViewModel)
}
