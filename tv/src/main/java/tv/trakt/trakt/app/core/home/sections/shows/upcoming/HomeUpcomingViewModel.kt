package tv.trakt.trakt.app.core.home.sections.shows.upcoming

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.Config.REFRESH_DATA_THRESHOLD_MINUTES
import tv.trakt.trakt.app.core.home.sections.shows.upcoming.usecases.GetUpcomingUseCase
import tv.trakt.trakt.app.core.sync.data.local.episodes.EpisodesSyncLocalSource
import tv.trakt.trakt.app.core.sync.data.local.movies.MoviesSyncLocalSource
import tv.trakt.trakt.app.core.sync.data.local.shows.ShowsSyncLocalSource
import tv.trakt.trakt.common.data.local.MediaModeLocalSource
import tv.trakt.trakt.common.helpers.extensions.nowUtc
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider.State.Foreground
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.calendar.CalendarItem
import java.time.ZonedDateTime

@Suppress("UNCHECKED_CAST")
internal class HomeUpcomingViewModel(
    private val getUpcomingUseCase: GetUpcomingUseCase,
    private val localShowsSyncSource: ShowsSyncLocalSource,
    private val localMoviesSyncSource: MoviesSyncLocalSource,
    private val localEpisodesSyncSource: EpisodesSyncLocalSource,
    private val appLifecycleProvider: AppLifecycleProvider,
    private val mediaModeLocalSource: MediaModeLocalSource,
) : ViewModel() {
    private val initialState = HomeUpcomingState()
    private var mode = MediaMode.Media
    private var dataJob: Job? = null

    private val itemsState = MutableStateFlow(initialState.items)
    private val loadingState = MutableStateFlow(initialState.isLoading)
    private val errorState = MutableStateFlow(initialState.error)

    private var loadedAt: ZonedDateTime? = null

    init {
        observeMode()
        observeApp()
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

                val items = getUpcomingUseCase.getUpcoming(mode)
                itemsState.update { items }

                loadedAt = nowUtc()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Failed to load data")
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
                if (loadedAt == null) {
                    return@launch
                }

                val showsWatchlistUpdatedAt = localShowsSyncSource.getWatchlistUpdatedAt()
                val showsWatchedUpdatedAt = localShowsSyncSource.getWatchedUpdatedAt()

                val moviesWatchlistUpdatedAt = localMoviesSyncSource.getWatchlistUpdatedAt()
                val moviesWatchedUpdatedAt = localMoviesSyncSource.getWatchedUpdatedAt()

                val localEpisodeHistoryUpdatedAt = localEpisodesSyncSource.getHistoryUpdatedAt()

                if (showsWatchlistUpdatedAt == null &&
                    showsWatchedUpdatedAt == null &&
                    moviesWatchlistUpdatedAt == null &&
                    moviesWatchedUpdatedAt == null &&
                    localEpisodeHistoryUpdatedAt == null
                ) {
                    return@launch
                }

                if (showsWatchlistUpdatedAt?.isAfter(loadedAt) == true ||
                    showsWatchedUpdatedAt?.isAfter(loadedAt) == true ||
                    moviesWatchlistUpdatedAt?.isAfter(loadedAt) == true ||
                    moviesWatchedUpdatedAt?.isAfter(loadedAt) == true ||
                    localEpisodeHistoryUpdatedAt?.isAfter(loadedAt) == true
                ) {
                    loadData(showLoading = false)
                    Timber.d("Updating upcoming items.")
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
        itemsState,
        errorState,
    ) { state ->
        HomeUpcomingState(
            isLoading = state[0] as Boolean,
            items = state[1] as ImmutableList<CalendarItem>?,
            error = state[2] as Exception?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
