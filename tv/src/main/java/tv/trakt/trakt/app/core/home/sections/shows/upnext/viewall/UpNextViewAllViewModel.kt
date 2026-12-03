package tv.trakt.trakt.app.core.home.sections.shows.upnext.viewall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.home.HomeConfig.HOME_PAGE_LIMIT
import tv.trakt.trakt.app.core.home.sections.shows.upnext.model.ProgressItem
import tv.trakt.trakt.app.core.home.sections.shows.upnext.usecases.GetMoviesUpNextUseCase
import tv.trakt.trakt.app.core.home.sections.shows.upnext.usecases.GetShowsUpNextUseCase
import tv.trakt.trakt.app.core.sync.data.local.episodes.EpisodesSyncLocalSource
import tv.trakt.trakt.app.core.sync.data.local.shows.ShowsSyncLocalSource
import tv.trakt.trakt.common.data.local.MediaModeLocalSource
import tv.trakt.trakt.common.helpers.extensions.nowUtc
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.ifMovies
import tv.trakt.trakt.common.model.ifShows
import java.time.ZonedDateTime

@Suppress("UNCHECKED_CAST")
internal class UpNextViewAllViewModel(
    private val getShowsUpNextUseCase: GetShowsUpNextUseCase,
    private val getMoviesUpNextUseCase: GetMoviesUpNextUseCase,
    private val localShowsSyncSource: ShowsSyncLocalSource,
    private val localEpisodesSyncSource: EpisodesSyncLocalSource,
    private val mediaModeLocalSource: MediaModeLocalSource,
) : ViewModel() {
    private val initialState = UpNextViewAllState()

    private val loadingState = MutableStateFlow(initialState.isLoading)
    private val loadingPageState = MutableStateFlow(initialState.isLoadingPage)
    private val itemsState = MutableStateFlow(initialState.items)
    private val errorState = MutableStateFlow(initialState.error)
    private val modeState = MutableStateFlow(initialState.mode)

    private var nextDataPage: Int = 1
    private var hasMoreData: Boolean = true

    private var loadedAt: ZonedDateTime? = null

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            modeState.update { mediaModeLocalSource.getMode() }
            loadData()
        }
    }

    private fun loadData(showLoading: Boolean = true) {
        if (loadingState.value || loadingPageState.value) {
            return
        }
        viewModelScope.launch {
            try {
                nextDataPage = 1
                itemsState.update { null }

                if (showLoading) {
                    loadingState.update { true }
                }

                coroutineScope {
                    val showsAsync = async {
                        modeState.value.ifShows {
                            getShowsUpNextUseCase.getShowsUpNext(
                                limit = HOME_PAGE_LIMIT,
                                page = 1,
                            )
                        }
                    }
                    val moviesAsync = async {
                        modeState.value.ifMovies {
                            getMoviesUpNextUseCase.getMoviesUpNext(
                                limit = HOME_PAGE_LIMIT,
                                page = 1,
                            )
                        }
                    }

                    val items = awaitAll(showsAsync, moviesAsync)
                        .flatten()
                        .distinctBy { it.key }
                        .sortedByDescending { it.sortKey }

                    itemsState.update {
                        items.toImmutableList()
                    }
                }

                nextDataPage += 1
                loadedAt = nowUtc()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.e(error, "Failed to load data")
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

                coroutineScope {
                    val showsAsync = async {
                        modeState.value.ifShows {
                            getShowsUpNextUseCase.getShowsUpNext(
                                limit = HOME_PAGE_LIMIT,
                                page = nextDataPage,
                            )
                        }
                    }
                    val moviesAsync = async {
                        modeState.value.ifMovies {
                            getMoviesUpNextUseCase.getMoviesUpNext(
                                limit = HOME_PAGE_LIMIT,
                                page = nextDataPage,
                            )
                        }
                    }

                    val items = awaitAll(showsAsync, moviesAsync)
                        .flatten()
                        .sortedByDescending { it.sortKey }

                    itemsState.update { current ->
                        current
                            ?.toPersistentList()
                            ?.plus(items)
                            ?.distinctBy { it.key }
                            ?.toImmutableList()
                    }

                    hasMoreData = (items.size >= HOME_PAGE_LIMIT)
                }

                nextDataPage += 1
                loadedAt = nowUtc()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                }
            } finally {
                loadingPageState.update { false }
            }
        }
    }

    fun updateData() {
        Timber.d("updateData called")
        viewModelScope.launch {
            try {
                if (loadedAt == null) {
                    // No data loaded yet, nothing to update
                    return@launch
                }

                val localWatchlistUpdatedAt = localShowsSyncSource.getWatchlistUpdatedAt()
                val localWatchedUpdatedAt = localShowsSyncSource.getWatchedUpdatedAt()
                val localEpisodeHistoryUpdatedAt = localEpisodesSyncSource.getHistoryUpdatedAt()

                if (localWatchlistUpdatedAt == null &&
                    localWatchedUpdatedAt == null &&
                    localEpisodeHistoryUpdatedAt == null
                ) {
                    return@launch
                }

                if (localWatchlistUpdatedAt?.isAfter(loadedAt) == true ||
                    localWatchedUpdatedAt?.isAfter(loadedAt) == true ||
                    localEpisodeHistoryUpdatedAt?.isAfter(loadedAt) == true
                ) {
                    loadData(showLoading = false)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error")
                }
            }
        }
    }

    val state = combine(
        loadingState,
        loadingPageState,
        itemsState,
        errorState,
        modeState,
    ) { state ->
        UpNextViewAllState(
            isLoading = state[0] as Boolean,
            isLoadingPage = state[1] as Boolean,
            items = state[2] as ImmutableList<ProgressItem>?,
            error = state[3] as Exception?,
            mode = state[4] as MediaMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
