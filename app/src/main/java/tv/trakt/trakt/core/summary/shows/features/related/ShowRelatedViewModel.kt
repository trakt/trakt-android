package tv.trakt.trakt.core.summary.shows.features.related

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.core.summary.related.model.RelatedMode
import tv.trakt.trakt.core.summary.related.usecases.RelatedModeUseCase
import tv.trakt.trakt.core.summary.shows.features.related.usecases.GetShowRelatedUseCase
import tv.trakt.trakt.helpers.collapsing.CollapseDelegate
import tv.trakt.trakt.helpers.collapsing.CollapsingManager
import tv.trakt.trakt.helpers.collapsing.model.CollapsingKey

internal class ShowRelatedViewModel(
    private val show: Show,
    private val getRelatedShowsUseCase: GetShowRelatedUseCase,
    private val relatedModeUseCase: RelatedModeUseCase,
    private val analytics: Analytics,
    private val collectionStateProvider: CollectionStateProvider,
    private val collapsingManager: CollapsingManager,
) : ViewModel() {
    private val initialState = ShowRelatedState()

    private val itemsState = MutableStateFlow(initialState.items)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)
    private val modeState = MutableStateFlow(initialState.mode)
    private val collapse = CollapseDelegate(
        manager = collapsingManager,
        scope = viewModelScope,
        key = CollapsingKey.ShowRelated,
    )

    init {
        observeMode()
        observeCollection()
    }

    private fun observeCollection() {
        collectionStateProvider
            .launchIn(viewModelScope)
    }

    private fun observeMode() {
        viewModelScope.launch {
            relatedModeUseCase.observeMode()
                .onEach { mode -> modeState.update { mode } }
                .collectLatest { mode -> loadData(mode) }
        }
    }

    private suspend fun loadData(mode: RelatedMode?) {
        try {
            loadingState.update { Loading }
            errorState.update { null }
            itemsState.update {
                getRelatedShowsUseCase.getRelatedShows(
                    showId = show.ids.trakt,
                    personalized = mode == RelatedMode.Personal,
                )
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                itemsState.update { null }
                errorState.update { error }
                Timber.recordError(error)
            }
        } finally {
            loadingState.update { Done }
        }
    }

    fun setMode(mode: RelatedMode) {
        if (mode == modeState.value) return
        modeState.update { mode }
        viewModelScope.launch {
            relatedModeUseCase.setMode(mode)
            analytics.logRelatedMode(
                source = "show_details",
                mode = mode.value,
            )
        }
    }

    fun setCollapsed(collapsed: Boolean) {
        collapse.set(collapsed)
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        itemsState,
        collectionStateProvider.stateFlow,
        loadingState,
        errorState,
        collapse.state,
        modeState,
    ) { state ->
        ShowRelatedState(
            items = state[0] as ImmutableList<Show>?,
            collection = state[1] as UserCollectionState,
            loading = state[2] as LoadingState,
            error = state[3] as Exception?,
            collapsed = state[4] as Boolean,
            mode = state[5] as RelatedMode?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
