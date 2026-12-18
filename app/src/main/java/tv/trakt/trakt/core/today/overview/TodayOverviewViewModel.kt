@file:OptIn(FlowPreview::class)

package tv.trakt.trakt.core.today.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.nowLocal
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.comments.usecases.GetCommentUseCase
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import tv.trakt.trakt.core.today.overview.model.TodayGrouping
import tv.trakt.trakt.core.today.overview.model.TodayOverview
import tv.trakt.trakt.core.today.usecases.GetTodayOverviewUseCase
import tv.trakt.trakt.core.today.usecases.TodayGroupingUseCase
import tv.trakt.trakt.helpers.navigation.MediaNavigationDelegate
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import kotlin.time.Duration.Companion.milliseconds

@Suppress("UNCHECKED_CAST")
internal class TodayOverviewViewModel(
    private val getOverviewUseCase: GetTodayOverviewUseCase,
    private val groupingUseCase: TodayGroupingUseCase,
    private val getCommentUseCase: GetCommentUseCase,
    private val analytics: Analytics,
    private val dataChanges: DataChanges,
    navigationFactory: MediaNavigationDelegate.Factory,
) : ViewModel() {
    private val now = nowLocal()
    private val initialState = TodayOverviewState(now = now)

    private val dayState = MutableStateFlow(initialState.day)
    private val groupingState = MutableStateFlow(initialState.grouping)
    private val overviewState = MutableStateFlow(initialState.overview)
    private val watchedState = MutableStateFlow(initialState.watchedKeys)
    private val dayCountsState = MutableStateFlow(initialState.dayCounts)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val commentState = MutableStateFlow(initialState.comment)
    private val navigation = navigationFactory.create(viewModelScope)

    private var loadJob: Job? = null
    private var refreshJob: Job? = null
    private var commentJob: Job? = null

    init {
        loadGrouping()
        loadData()
        loadDayCounts()
        observeChanges()

        analytics.logScreenView(
            screenName = "today",
        )
    }

    private fun loadGrouping() {
        viewModelScope.launch {
            try {
                val stored = groupingUseCase.getGrouping() ?: return@launch
                groupingState.compareAndSet(initialState.grouping, stored)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.w(error, "Failed to load today grouping")
                }
            }
        }
    }

    private fun loadData() {
        loadJob?.cancel()
        refreshJob?.cancel()
        loadJob = viewModelScope.launch {
            loadingState.update { Loading }
            try {
                val overview = getOverviewUseCase.getOverview(dayState.value, now)
                overviewState.update { overview }
                watchedState.update { getOverviewUseCase.getWatchedKeys(overview.titles) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                    overviewState.update { TodayOverview() }
                }
            } finally {
                if (isActive) {
                    loadingState.update { Done }
                }
            }
        }
    }

    private fun observeChanges() {
        viewModelScope.launch {
            dataChanges.observe(Kind.Watchlist, Kind.History, Kind.CheckIn)
                .debounce(200.milliseconds)
                .collect { refreshForYou() }
        }
    }

    private fun refreshForYou() {
        if (loadJob?.isActive == true) return

        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            try {
                val overview = getOverviewUseCase.refreshForYou(dayState.value, now)
                overviewState.update { overview }
                watchedState.update { getOverviewUseCase.getWatchedKeys(overview.titles) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadDayCounts() {
        viewModelScope.launch {
            try {
                dayCountsState.update { getOverviewUseCase.getDayCounts(now) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                    dayCountsState.update { persistentMapOf() }
                }
            }
        }
    }

    fun selectDay(day: TodayDayKind) {
        if (day == dayState.value) return

        analytics.today.logDay(day.value)
        dayState.update { day }
        loadData()
    }

    fun selectGrouping(grouping: TodayGrouping) {
        if (grouping == groupingState.value) return

        analytics.today.logGrouping(grouping.value)
        groupingState.update { grouping }
        viewModelScope.launch {
            try {
                groupingUseCase.setGrouping(grouping)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.w(error, "Failed to save today grouping")
                }
            }
        }
    }

    fun navigateToMedia(media: TodayMedia) {
        when (media) {
            is TodayMedia.MovieMedia -> navigation.toMovie(media.movie)
            is TodayMedia.ShowMedia -> navigation.toShow(media.show)
        }
    }

    fun navigateToForYou(item: TodayForYouItem) {
        when (item) {
            is TodayForYouItem.UpNext -> navigation.toEpisode(item.show, item.episode)
            is TodayForYouItem.StartWatching -> navigateToMedia(item.media)
        }
    }

    fun clearNavigation() {
        navigation.clear()
    }

    fun openComment(commentId: TraktId) {
        commentJob?.cancel()
        commentJob = viewModelScope.launch {
            try {
                commentState.update { getCommentUseCase.getComment(commentId) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (error.getHttpCode() != HTTP_NOT_FOUND) {
                        Timber.recordError(error)
                    }
                }
            }
        }
    }

    fun clearComment() {
        commentJob?.cancel()
        commentState.update { null }
    }

    val state = combine(
        dayState,
        groupingState,
        overviewState,
        watchedState,
        dayCountsState,
        loadingState,
        navigation.show,
        navigation.movie,
        navigation.episode,
        commentState,
    ) { state ->
        TodayOverviewState(
            now = now,
            day = state[0] as TodayDayKind,
            grouping = state[1] as TodayGrouping,
            overview = state[2] as TodayOverview?,
            watchedKeys = state[3] as ImmutableSet<String>,
            dayCounts = state[4] as ImmutableMap<TodayDayKind, Int>?,
            loading = state[5] as LoadingState,
            navigateShow = state[6] as TraktId?,
            navigateMovie = state[7] as TraktId?,
            navigateEpisode = state[8] as Pair<TraktId, Episode>?,
            comment = state[9] as Comment?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
