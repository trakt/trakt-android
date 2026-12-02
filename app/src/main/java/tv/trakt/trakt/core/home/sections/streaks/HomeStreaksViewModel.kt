@file:OptIn(FlowPreview::class)

package tv.trakt.trakt.core.home.sections.streaks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.observeForegroundRefresh
import tv.trakt.trakt.core.filters.data.GlobalFilterManager
import tv.trakt.trakt.core.home.sections.streaks.data.StreaksManager
import tv.trakt.trakt.core.home.sections.streaks.model.MonthlyStreakData
import kotlin.time.Duration.Companion.milliseconds

@Suppress("UNCHECKED_CAST")
internal class HomeStreaksViewModel(
    private val streaksManager: StreaksManager,
    private val filtersManager: GlobalFilterManager,
    private val dataChanges: DataChanges,
    private val appLifecycleProvider: AppLifecycleProvider,
) : ViewModel() {
    private val initialState = HomeStreaksState()

    private var dataJob: Job? = null

    init {
        observeMode()
        observeProgress()
        observeForeground()
        loadData()
    }

    private fun observeForeground() {
        appLifecycleProvider.observeForegroundRefresh()
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    private fun observeProgress() {
        dataChanges.observe(Kind.Progress)
            .debounce(300.milliseconds)
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    private fun observeMode() {
        filtersManager.observeFilter()
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            try {
                streaksManager.loadStreakData(
                    localDay = nowLocalDay(),
                    mode = filtersManager.getFilter().mode,
                )
            } catch (error: Exception) {
                error.rethrowCancellation { }
            }
        }
    }

    val state = combine(
        streaksManager.observeStreakData(),
    ) { state ->
        HomeStreaksState(
            data = state[0] as MonthlyStreakData?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
