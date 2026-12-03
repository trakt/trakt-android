package tv.trakt.trakt.app.core.shows.features.anticipated

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.app.core.shows.ShowsConfig.SHOWS_PAGE_LIMIT
import tv.trakt.trakt.app.core.shows.usecase.GetAnticipatedShowsUseCase
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.discover.DiscoverItem

@Suppress("UNCHECKED_CAST")
internal class ShowsAnticipatedViewAllViewModel(
    private val getItemsUseCase: GetAnticipatedShowsUseCase,
    private val collectionStateProvider: CollectionStateProvider,
) : ViewModel() {
    private val initialState = ShowsAnticipatedViewAllState()

    private val loadingState = MutableStateFlow(initialState.isLoading)
    private val loadingPageState = MutableStateFlow(initialState.isLoadingPage)
    private val showsState = MutableStateFlow(initialState.shows)
    private val errorState = MutableStateFlow(initialState.error)

    private var nextDataPage: Int = 1
    private var hasMoreData: Boolean = true

    init {
        loadData()

        observeData()
    }

    private fun observeData() {
        collectionStateProvider
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                loadingState.update { true }

                val shows = getItemsUseCase.getAnticipatedShows(
                    limit = SHOWS_PAGE_LIMIT,
                    page = 1,
                )
                showsState.update { shows }

                nextDataPage += 1
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                }
            } finally {
                loadingState.update { false }
            }
        }
    }

    fun loadNextDataPage() {
        if (loadingPageState.value || !hasMoreData) {
            return
        }
        viewModelScope.launch {
            try {
                loadingPageState.update { true }

                val shows = getItemsUseCase.getAnticipatedShows(
                    limit = SHOWS_PAGE_LIMIT,
                    page = nextDataPage,
                )

                showsState.update { current ->
                    current
                        ?.toPersistentList()
                        ?.plus(shows)
                        ?.distinctBy { it.show.ids.trakt }
                        ?.toImmutableList()
                }

                hasMoreData = (shows.size >= SHOWS_PAGE_LIMIT)
                nextDataPage += 1
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                }
            } finally {
                loadingPageState.update { false }
            }
        }
    }

    val state = combine(
        loadingState,
        loadingPageState,
        showsState,
        collectionStateProvider.stateFlow,
        errorState,
    ) { state ->
        ShowsAnticipatedViewAllState(
            isLoading = state[0] as Boolean,
            isLoadingPage = state[1] as Boolean,
            shows = state[2] as ImmutableList<DiscoverItem.ShowItem>?,
            collection = state[3] as UserCollectionState,
            error = state[4] as Exception?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
