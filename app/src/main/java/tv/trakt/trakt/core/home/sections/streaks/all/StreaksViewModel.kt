package tv.trakt.trakt.core.home.sections.streaks.all

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.core.filters.data.GlobalFilterManager
import tv.trakt.trakt.core.home.sections.streaks.data.StreaksManager
import tv.trakt.trakt.core.home.sections.streaks.model.MonthlyStreakData

@Suppress("UNCHECKED_CAST")
internal class StreaksViewModel(
    streaksManager: StreaksManager,
    private val filtersManager: GlobalFilterManager,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = StreaksState()

    private val modeState = MutableStateFlow<MediaMode?>(null)
    private val dataState = MutableStateFlow<MonthlyStreakData?>(null)

    init {
        analytics.logDrilldown(source = "stats", type = "streak")

        streaksManager.observeStreakData()
            .onEach { data ->
                modeState.update { filtersManager.getFilter().mode }
                dataState.update { data }
            }
            .launchIn(viewModelScope)
    }

    val state = combine(
        modeState,
        dataState,
    ) { state ->
        StreaksState(
            mode = state[0] as MediaMode?,
            data = state[1] as MonthlyStreakData?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
