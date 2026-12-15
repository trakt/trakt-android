package tv.trakt.trakt.core.share.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.core.share.ShareViewModel
import tv.trakt.trakt.core.share.panel.SharePanelViewModel
import tv.trakt.trakt.core.main.ui.watchlistprompt.WatchlistPromptViewModel

internal val shareModule = module {
    viewModelOf(::ShareViewModel)
    viewModelOf(::SharePanelViewModel)
    viewModelOf(::WatchlistPromptViewModel)
}
