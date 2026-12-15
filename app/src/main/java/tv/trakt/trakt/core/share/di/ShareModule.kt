package tv.trakt.trakt.core.share.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.common.analytics.experiments.usecases.GetExperimentVariantUseCase
import tv.trakt.trakt.core.main.ui.watchlistprompt.WatchlistPromptViewModel
import tv.trakt.trakt.core.share.ShareViewModel
import tv.trakt.trakt.core.share.panel.SharePanelViewModel

internal val shareModule = module {
    factoryOf(::GetExperimentVariantUseCase)
    viewModelOf(::ShareViewModel)
    viewModelOf(::SharePanelViewModel)
    viewModelOf(::WatchlistPromptViewModel)
}
