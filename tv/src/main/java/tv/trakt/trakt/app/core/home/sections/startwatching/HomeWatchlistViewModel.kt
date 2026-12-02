package tv.trakt.trakt.app.core.home.sections.startwatching

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.Config.REFRESH_DATA_THRESHOLD_MINUTES
import tv.trakt.trakt.app.core.home.HomeConfig.HOME_SECTION_LIMIT
import tv.trakt.trakt.app.core.home.HomeConfig.HOME_WATCHLIST_PAGE_LIMIT
import tv.trakt.trakt.app.core.home.sections.startwatching.model.WatchlistItem
import tv.trakt.trakt.app.core.home.sections.startwatching.usecases.GetHomeMoviesWatchlistItemsUseCase
import tv.trakt.trakt.app.core.home.sections.startwatching.usecases.GetHomeShowsWatchlistItemsUseCase
import tv.trakt.trakt.app.core.sync.data.local.movies.MoviesSyncLocalSource
import tv.trakt.trakt.app.core.sync.data.local.shows.ShowsSyncLocalSource
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.data.local.MediaModeLocalSource
import tv.trakt.trakt.common.helpers.extensions.nowUtc
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider.State.Foreground
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.ifMovies
import tv.trakt.trakt.common.model.ifShows
import tv.trakt.trakt.common.model.pagination.Pagination
import java.time.ZonedDateTime

@Suppress("UNCHECKED_CAST")
internal class HomeWatchlistViewModel(
    private val getShowsUseCase: GetHomeShowsWatchlistItemsUseCase,
    private val getMoviesUseCase: GetHomeMoviesWatchlistItemsUseCase,
    private val localMoviesSyncSource: MoviesSyncLocalSource,
    private val localShowsSyncSource: ShowsSyncLocalSource,
    private val dataChanges: DataChanges,
    private val appLifecycleProvider: AppLifecycleProvider,
    private val mediaModeLocalSource: MediaModeLocalSource,
) : ViewModel() {
    private val initialState = HomeWatchlistState()
    private var mode = MediaMode.Media

    private val itemsState = MutableStateFlow(initialState.items)
    private val loadingState = MutableStateFlow(initialState.isLoading)
    private val errorState = MutableStateFlow(initialState.error)

    private var loadedAt: ZonedDateTime? = null
    private var dataJob: Job? = null

    init {
        observeMode()
        observeApp()
        observeData()
    }

    private fun observeApp() {
        appLifecycleProvider.observeState(Foreground)
            .filter {
                loadedAt != null &&
                    nowUtc().minusMinutes(REFRESH_DATA_THRESHOLD_MINUTES).isAfter(loadedAt)
            }
            .onEach {
                loadData(showLoading = false)
            }
            .launchIn(viewModelScope)
    }

    @OptIn(FlowPreview::class)
    private fun observeData() {
        dataChanges.observe(Kind.History)
            .debounce(250)
            .onEach {
                loadData(showLoading = false)
            }
            .launchIn(viewModelScope)
    }

    private fun observeMode() {
        mediaModeLocalSource.observeMode()
            .onEach {
                mode = it
                loadData()
            }
            .launchIn(viewModelScope)
    }

    private fun loadData(showLoading: Boolean = true) {
        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            try {
                if (showLoading) {
                    loadingState.update { true }
                }

                coroutineScope {
                    val showsAsync = async {
                        mode.ifShows {
                            getShowsUseCase.getItems(Pagination(1, HOME_WATCHLIST_PAGE_LIMIT))
                        }
                    }
                    val moviesAsync = async {
                        mode.ifMovies {
                            getMoviesUseCase.getItems(Pagination(1, HOME_WATCHLIST_PAGE_LIMIT))
                        }
                    }
                    awaitAll(showsAsync, moviesAsync)
                }
                    .flatten()
                    .distinctBy { it.key }
                    .sortedWith(
                        compareByDescending<WatchlistItem> { it.released }
                            .thenByDescending { it.listedAt },
                    )
                    .take(HOME_SECTION_LIMIT)
                    .also { items ->
                        itemsState.update {
                            items.toImmutableList()
                        }
                    }

                loadedAt = nowUtc()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading watchlist movies")
                    errorState.update { error }
                }
            } finally {
                loadingState.update { false }
            }
        }
    }

    fun updateData() {
        Timber.d("updateData called")
        viewModelScope.launch {
            try {
                val localShowsUpdatedAt = localShowsSyncSource.getWatchlistUpdatedAt()
                val localMoviesUpdatedAt = localMoviesSyncSource.getWatchlistUpdatedAt()

                if (
                    (localShowsUpdatedAt != null && loadedAt?.isBefore(localShowsUpdatedAt) == true) ||
                    (localMoviesUpdatedAt != null && loadedAt?.isBefore(localMoviesUpdatedAt) == true)
                ) {
                    loadData(showLoading = false)
                    Timber.d("Updating watchlist movies")
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error")
                }
            }
        }
    }

    val state: StateFlow<HomeWatchlistState> = combine(
        itemsState,
        loadingState,
        errorState,
    ) { state ->
        HomeWatchlistState(
            items = state[0] as ImmutableList<WatchlistItem>?,
            isLoading = state[1] as Boolean,
            error = state[2] as Exception?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
