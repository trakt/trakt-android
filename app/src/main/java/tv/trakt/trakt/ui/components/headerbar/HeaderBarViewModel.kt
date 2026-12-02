package tv.trakt.trakt.ui.components.headerbar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.core.filters.data.GlobalFilterManager
import tv.trakt.trakt.core.settings.usecases.SeasonalThemeUseCase
import tv.trakt.trakt.ui.theme.model.SeasonalTheme

@Suppress("UNCHECKED_CAST")
internal class HeaderBarViewModel(
    private val filterManager: GlobalFilterManager,
    private val seasonalThemeUseCase: SeasonalThemeUseCase,
) : ViewModel() {
    private val initialState = HeaderBarState(
        filter = filterManager.getFilter(),
        season = seasonalThemeUseCase.currentSeason(),
    )

    private val seasonState = MutableStateFlow(initialState.season)

    fun setMediaMode(mode: MediaMode) {
        viewModelScope.launch {
            filterManager.setFilter(filterManager.getFilter().copy(mode = mode))
        }
    }

    fun setSeasonEnabled(enabled: Boolean) {
        val season = seasonState.value ?: return
        viewModelScope.launch {
            seasonalThemeUseCase.setEnabled(season, enabled)
        }
    }

    val state = combine(
        filterManager.observeFilter(),
        seasonState,
    ) { state ->
        HeaderBarState(
            filter = state[0] as GlobalFilter,
            season = state[1] as SeasonalTheme?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
