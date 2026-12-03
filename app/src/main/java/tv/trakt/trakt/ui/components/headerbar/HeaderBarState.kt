package tv.trakt.trakt.ui.components.headerbar

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.ui.theme.model.SeasonalTheme

@Immutable
internal data class HeaderBarState(
    val filter: GlobalFilter = GlobalFilter.Default,
    val season: SeasonalTheme? = null,
)
