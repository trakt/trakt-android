package tv.trakt.trakt.core.profile.sections.screentime.all

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.model.profile.ScreenTimeData
import java.time.LocalDate

@Suppress("UNCHECKED_CAST")
internal class ScreenTimeAllViewModel(
    data: ScreenTimeData,
) : ViewModel() {
    private val initialState = ScreenTimeAllState(
        rangeStart = nowLocalDay().minusDays(6),
        data = data,
    )

    private val rangeStartState = MutableStateFlow(initialState.rangeStart)
    private val dataState = MutableStateFlow(initialState.data)

    val state = combine(
        rangeStartState,
        dataState,
    ) { state ->
        ScreenTimeAllState(
            rangeStart = state[0] as LocalDate?,
            data = state[1] as ScreenTimeData?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
