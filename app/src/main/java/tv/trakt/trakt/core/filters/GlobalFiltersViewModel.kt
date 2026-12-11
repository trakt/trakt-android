package tv.trakt.trakt.core.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.streamings.model.StreamingServiceOptions
import tv.trakt.trakt.common.core.streamings.usecase.GetStreamingServiceOptionsUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode.Advanced
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode.Simple
import tv.trakt.trakt.core.filters.data.GlobalFilterManager
import tv.trakt.trakt.core.filters.navigation.GlobalFiltersOptions

@Suppress("UNCHECKED_CAST")
internal class GlobalFiltersViewModel(
    private val options: GlobalFiltersOptions,
    private val filterManager: GlobalFilterManager,
    private val sessionManager: SessionManager,
    private val getStreamingServiceOptionsUseCase: GetStreamingServiceOptionsUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = GlobalFiltersState(
        mode = filterManager.getMode(),
        filter = options.initial ?: filterManager.getFilter(),
        parentalGuideExpanded = filterManager.isParentalGuideExpanded(),
        ratingsExpanded = filterManager.isRatingsExpanded(),
    )
    private val modeState = MutableStateFlow(initialState.mode)
    private val filterState = MutableStateFlow(initialState.filter)
    private val parentalGuideExpandedState = MutableStateFlow(initialState.parentalGuideExpanded)
    private val ratingsExpandedState = MutableStateFlow(initialState.ratingsExpanded)
    private val likedGenresState = MutableStateFlow(initialState.likedGenres)
    private val streamingOptionsState = MutableStateFlow(initialState.streamingOptions)

    init {
        observeLikedGenres()
        loadStreamingOptions()
    }

    private fun loadStreamingOptions() {
        viewModelScope.launch {
            try {
                streamingOptionsState.update { getStreamingServiceOptionsUseCase.getOptions() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun observeLikedGenres() {
        sessionManager.observeProfile()
            .map { it?.settings?.likedGenres?.toImmutableList() }
            .distinctUntilChanged()
            .onEach { liked -> likedGenresState.update { liked } }
            .launchIn(viewModelScope)
    }

    fun applyFilter(filter: GlobalFilter) {
        viewModelScope.launch {
            val previous = filterState.value
            filterState.update { filter }
            if (options.global) {
                filterManager.setFilter(filter)
            }
            logFilterChanges(previous = previous, current = filter)
        }
    }

    private fun logFilterChanges(
        previous: GlobalFilter,
        current: GlobalFilter,
    ) {
        val mode = modeState.value ?: return
        current.changesFrom(previous).forEach { change ->
            analytics.logFilter(
                id = change.key,
                set = change.set,
                mode = mode.name,
            )
        }
    }

    fun applyMode(mode: GlobalFilterMode) {
        viewModelScope.launch {
            val currentMode = modeState.value

            if (currentMode == Advanced && mode == Simple) {
                with(
                    GlobalFilter.Default.copy(
                        mode = filterState.value.mode,
                    ),
                ) {
                    filterState.update { this }
                    if (options.global) {
                        filterManager.setFilter(this)
                    }
                }
            }

            modeState.update { mode }
            if (options.global) {
                filterManager.setMode(mode)
            }
        }
    }

    fun setParentalGuideExpanded(expanded: Boolean) {
        parentalGuideExpandedState.update { expanded }
        viewModelScope.launch {
            filterManager.setParentalGuideExpanded(expanded)
        }
    }

    fun setRatingsExpanded(expanded: Boolean) {
        ratingsExpandedState.update { expanded }
        viewModelScope.launch {
            filterManager.setRatingsExpanded(expanded)
        }
    }

    val state = combine(
        filterState,
        modeState,
        parentalGuideExpandedState,
        likedGenresState,
        streamingOptionsState,
        ratingsExpandedState,
    ) { state ->
        GlobalFiltersState(
            filter = state[0] as GlobalFilter,
            mode = state[1] as GlobalFilterMode?,
            parentalGuideExpanded = state[2] as Boolean,
            likedGenres = state[3] as ImmutableList<MediaGenre>?,
            streamingOptions = state[4] as StreamingServiceOptions,
            ratingsExpanded = state[5] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
