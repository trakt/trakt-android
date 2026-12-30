package tv.trakt.trakt.core.today.stories

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.data.local.TodaySeenLocalSource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.comments.features.details.CommentDetailsDelegate
import tv.trakt.trakt.core.today.model.TodayStoryGroup
import tv.trakt.trakt.core.today.model.analyticsType
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import tv.trakt.trakt.core.today.stories.navigation.TodayStoriesDestination
import tv.trakt.trakt.core.today.usecases.GetTodayStoriesUseCase
import tv.trakt.trakt.helpers.navigation.MediaNavigationDelegate
import java.time.Duration
import java.time.Instant

private const val OPEN_SOURCE_NAVBAR = "navbar"
private const val OPEN_SOURCE_OVERVIEW = "overview"

private const val CLOSE_REASON_CLOSE = "close"
private const val CLOSE_REASON_END = "end"
private const val CLOSE_REASON_LEAVE = "leave"
private const val ACTION_DETAILS = "details"

internal sealed interface TodayStoriesEvent {
    data object Close : TodayStoriesEvent
}

@Suppress("UNCHECKED_CAST")
internal class TodayStoriesViewModel(
    savedStateHandle: SavedStateHandle,
    private val getTodayStoriesUseCase: GetTodayStoriesUseCase,
    private val seenSource: TodaySeenLocalSource,
    private val analytics: Analytics,
    navigationFactory: MediaNavigationDelegate.Factory,
    commentDetailsFactory: CommentDetailsDelegate.Factory,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<TodayStoriesDestination>()
    private val initialState = TodayStoriesState(
        position = TodayStoryPosition(groupKey = destination.startKey),
    )

    private val groupsState = MutableStateFlow(initialState.groups)
    private val positionState = MutableStateFlow(initialState.position)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val navigation = navigationFactory.create(viewModelScope)
    private val commentDetails = commentDetailsFactory.create(viewModelScope)

    private var openedAt: Instant? = null
    private var shownFrames = emptySet<String>()
    private var shownGroups = emptySet<String>()
    private var detailsFrameType: String? = null

    // Declared above init: the first load can emit before a property below state is initialised.
    @Suppress("ViewModelStateLast")
    val events: Flow<TodayStoriesEvent>
        field = MutableSharedFlow<TodayStoriesEvent>(replay = 0)

    init {
        loadData()

        analytics.logScreenView(
            screenName = "today_stories",
        )
    }

    // Groups are a snapshot taken on open, so stories do not reshuffle while being watched.
    private fun loadData() {
        viewModelScope.launch {
            try {
                val groups = when (val day = destination.overviewDay) {
                    null -> {
                        getTodayStoriesUseCase
                            .getLocalStories(MediaMode.Media)
                            .ifEmpty {
                                loadingState.update { Loading }
                                getTodayStoriesUseCase.getStories(MediaMode.Media)
                            }
                    }
                    else -> {
                        getTodayStoriesUseCase.getOverviewStories(MediaMode.Media, day)
                    }
                }

                groupsState.update { groups }

                val group = current().group
                if (group == null) {
                    events.emit(TodayStoriesEvent.Close)
                    return@launch
                }

                val seenAt = seenSource.observeSeen().first()
                startTracking(hasUnseen = groups.any { !it.isSeen(seenAt) })
                enterGroup(group)

                // Seen keys are shared with the navbar's current stories, so past days must not touch them.
                if (destination.overviewDay in listOf(null, TodayDayKind.Today)) {
                    markAllSeen(groups)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
                events.emit(TodayStoriesEvent.Close)
            } finally {
                loadingState.update { Done }
            }
        }
    }

    fun next() {
        val current = current()
        val group = current.group ?: return

        when {
            current.frameIndex < group.frames.lastIndex -> showFrame(current.frameIndex + 1)
            current.groupIndex < current.groups.lastIndex -> showGroup(current.groupIndex + 1, 0)
            else -> close(CLOSE_REASON_END)
        }
    }

    fun previous() {
        val current = current()

        if (current.frameIndex > 0) {
            showFrame(current.frameIndex - 1)
            return
        }

        val previous = current.groups.getOrNull(current.groupIndex - 1) ?: return
        showGroup(current.groupIndex - 1, previous.frames.lastIndex)
    }

    fun nextGroup() {
        val current = current()
        if (current.groupIndex >= current.groups.lastIndex) {
            close(CLOSE_REASON_END)
            return
        }
        showGroup(current.groupIndex + 1, 0)
    }

    fun previousGroup() {
        val current = current()
        if (current.groupIndex <= 0) {
            close(CLOSE_REASON_CLOSE)
            return
        }
        showGroup(current.groupIndex - 1, 0)
    }

    fun selectGroup(index: Int) {
        if (index == current().groupIndex) return
        showGroup(index, 0)
    }

    fun logSpoilerReveal() {
        analytics.comments.logSpoilerReveal()
    }

    /** Called before navigating out of the viewer, e.g. to a user profile. */
    fun leave() {
        finishTracking(CLOSE_REASON_LEAVE)
    }

    fun navigateToMedia(media: TodayMedia) {
        detailsFrameType = current().frame?.analyticsType
        when (media) {
            is TodayMedia.MovieMedia -> navigation.toMovie(media.movie)
            is TodayMedia.ShowMedia -> navigation.toShow(media.show)
        }
    }

    /** Called once the media is cached, right before opening its details. */
    fun leaveToDetails() {
        detailsFrameType?.let {
            analytics.today.logAction(action = ACTION_DETAILS, frame = it)
        }
        detailsFrameType = null
        leave()
    }

    fun clearNavigation() {
        navigation.clear()
    }

    fun openComment(comment: FollowingActivity.Detail.Comment) {
        commentDetails.open(comment.id.toInt().toTraktId())
    }

    fun clearComment() {
        commentDetails.clear()
    }

    private fun close(reason: String) {
        finishTracking(reason)
        viewModelScope.launch { events.emit(TodayStoriesEvent.Close) }
    }

    private fun showFrame(index: Int) {
        positionState.update { it.copy(frameIndex = index) }
        noteShown()
    }

    private fun showGroup(
        index: Int,
        frameIndex: Int,
    ) {
        val group = groupsState.value.getOrNull(index) ?: return

        positionState.update {
            TodayStoryPosition(
                groupKey = group.key,
                frameIndex = frameIndex,
            )
        }
        enterGroup(group)
    }

    private fun startTracking(hasUnseen: Boolean) {
        openedAt = nowUtcInstant()
        analytics.today.logOpen(
            source = if (destination.overviewDay != null) OPEN_SOURCE_OVERVIEW else OPEN_SOURCE_NAVBAR,
            hasUnseen = hasUnseen,
        )
    }

    private fun enterGroup(group: TodayStoryGroup) {
        if (openedAt == null) return

        analytics.today.logStory(type = group.analyticsType)
        noteShown()
    }

    private fun noteShown() {
        val current = current()
        val group = current.group ?: return
        val frame = current.frame ?: return

        shownGroups = shownGroups + group.key
        shownFrames = shownFrames + frame.key
    }

    private fun finishTracking(reason: String) {
        val opened = openedAt ?: return
        openedAt = null

        analytics.today.logClose(
            reason = reason,
            durationMs = Duration.between(opened, nowUtcInstant()).toMillis(),
            frames = shownFrames.size,
            groups = shownGroups.size,
        )
    }

    override fun onCleared() {
        finishTracking(CLOSE_REASON_CLOSE)
        super.onCleared()
    }

    private fun markAllSeen(groups: List<TodayStoryGroup>) {
        viewModelScope.launch {
            try {
                seenSource.markSeen(keys = groups.map { it.key }, seenAt = nowUtcInstant())
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun current(): TodayStoriesState {
        return TodayStoriesState(
            groups = groupsState.value,
            position = positionState.value,
        )
    }

    val state = combine(
        groupsState,
        positionState,
        loadingState,
        navigation.show,
        navigation.movie,
        commentDetails.comment,
    ) { state ->
        TodayStoriesState(
            groups = state[0] as ImmutableList<TodayStoryGroup>,
            position = state[1] as TodayStoryPosition,
            loading = state[2] as LoadingState,
            navigateShow = state[3] as TraktId?,
            navigateMovie = state[4] as TraktId?,
            comment = state[5] as Comment?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
