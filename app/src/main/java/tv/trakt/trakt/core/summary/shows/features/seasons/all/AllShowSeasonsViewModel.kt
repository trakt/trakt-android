package tv.trakt.trakt.core.summary.shows.features.seasons.all

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.comments.usecases.GetCommentReactionsUseCase
import tv.trakt.trakt.common.core.comments.usecases.GetCommentRepliesUseCase
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.data.local.EpisodeLocalSource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.isNotNull
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.model.reactions.Reaction
import tv.trakt.trakt.common.model.reactions.ReactionsSummary
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.comments.features.translation.data.CommentTranslationsStore
import tv.trakt.trakt.core.comments.features.translation.model.CommentTranslationEvent
import tv.trakt.trakt.core.comments.features.translation.model.CommentTranslationEvent.OpenExternalTranslation
import tv.trakt.trakt.core.comments.features.translation.model.CommentTranslations
import tv.trakt.trakt.core.comments.model.CommentsFilter
import tv.trakt.trakt.core.comments.usecases.GetCommentsLanguageUseCase
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase
import tv.trakt.trakt.core.reactions.usecases.ScheduleCommentReactionUseCase
import tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers.SeasonCommentsController
import tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers.SeasonEpisodeRatingController
import tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers.SeasonHistoryController
import tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers.SeasonRatingController
import tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers.SeasonReactionsController
import tv.trakt.trakt.core.summary.shows.features.seasons.all.navigation.AllShowSeasonsDestination
import tv.trakt.trakt.core.summary.shows.features.seasons.all.usecases.GetSeasonCommentsUseCase
import tv.trakt.trakt.core.summary.shows.features.seasons.all.usecases.GetSeasonPeopleUseCase
import tv.trakt.trakt.core.summary.shows.features.seasons.model.SeasonItem
import tv.trakt.trakt.core.summary.shows.features.seasons.model.SeasonsMode
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons.Helpers.markWatchedEpisodes
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons.Helpers.markWatchedSeasons
import tv.trakt.trakt.core.summary.shows.features.seasons.usecases.GetShowSeasonsUseCase
import tv.trakt.trakt.core.summary.shows.usecases.GetShowDetailsUseCase
import tv.trakt.trakt.core.summary.ui.people.PeopleMode
import tv.trakt.trakt.core.sync.usecases.UpdateEpisodeHistoryUseCase
import tv.trakt.trakt.core.user.usecases.reactions.LoadUserReactionsUseCase
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
internal class AllShowSeasonsViewModel(
    savedStateHandle: SavedStateHandle,
    private val scheduleReactionUseCase: ScheduleCommentReactionUseCase,
    private val scheduleRatingUseCase: ScheduleRatingUseCase,
    private val getShowDetailsUseCase: GetShowDetailsUseCase,
    private val getSeasonsUseCase: GetShowSeasonsUseCase,
    private val getSeasonsPeopleUseCase: GetSeasonPeopleUseCase,
    private val getSeasonCommentsUseCase: GetSeasonCommentsUseCase,
    private val getCommentsLanguageUseCase: GetCommentsLanguageUseCase,
    private val getCommentRepliesUseCase: GetCommentRepliesUseCase,
    private val getCommentReactionsUseCase: GetCommentReactionsUseCase,
    private val loadUserReactionsUseCase: LoadUserReactionsUseCase,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val dataChanges: DataChanges,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val updateEpisodeHistoryUseCase: UpdateEpisodeHistoryUseCase,
    private val episodeLocalSource: EpisodeLocalSource,
    private val sessionManager: SessionManager,
    private val analytics: Analytics,
    private val translationsStore: CommentTranslationsStore,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<AllShowSeasonsDestination>()
    private val showId = destination.showId.toTraktId()

    private val initialState = AllShowSeasonsState(backgroundUrl = destination.backgroundUrl)
    private val origin = ChangeOrigin.unique()

    private val backgroundState = MutableStateFlow(initialState.backgroundUrl)
    private val userState = MutableStateFlow(initialState.user)
    private val showState = MutableStateFlow(initialState.show)
    private val modeState = MutableStateFlow(initialState.mode)
    private val peopleModeState = MutableStateFlow(initialState.peopleMode)
    private val itemsState = MutableStateFlow(initialState.items)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val navigateEpisodeState = MutableStateFlow(initialState.navigateEpisode)
    private val infoState = MutableStateFlow(initialState.info)
    private val errorState = MutableStateFlow(initialState.error)
    private val watchedUntilPromptState = MutableStateFlow(initialState.watchedUntilPrompt)

    private val reactions = SeasonReactionsController(
        scope = viewModelScope,
        scheduleReactionUseCase = scheduleReactionUseCase,
        getCommentReactionsUseCase = getCommentReactionsUseCase,
        loadUserReactionsUseCase = loadUserReactionsUseCase,
        sessionManager = sessionManager,
        dataChanges = dataChanges,
    )

    private val rating = SeasonRatingController(
        scope = viewModelScope,
        scheduleRatingUseCase = scheduleRatingUseCase,
        loadUserRatingsUseCase = loadUserRatingsUseCase,
        sessionManager = sessionManager,
        dataChanges = dataChanges,
        currentSeason = { itemsState.value.selectedSeason },
    )

    private val episodeRating = SeasonEpisodeRatingController(
        scope = viewModelScope,
        scheduleRatingUseCase = scheduleRatingUseCase,
        loadUserRatingsUseCase = loadUserRatingsUseCase,
        sessionManager = sessionManager,
        dataChanges = dataChanges,
    )

    private val history = SeasonHistoryController(
        scope = viewModelScope,
        sessionManager = sessionManager,
        loadUserProgressUseCase = loadUserProgressUseCase,
        updateEpisodeHistoryUseCase = updateEpisodeHistoryUseCase,
        analytics = analytics,
        showId = showId,
        origin = origin,
        itemsState = itemsState,
        onInfo = { info -> infoState.update { info } },
        onError = { error -> errorState.update { error } },
        onWatchedUntilPrompt = { episode -> watchedUntilPromptState.update { episode } },
    )

    private val comments = SeasonCommentsController(
        scope = viewModelScope,
        getSeasonCommentsUseCase = getSeasonCommentsUseCase,
        getCommentsLanguageUseCase = getCommentsLanguageUseCase,
        getCommentRepliesUseCase = getCommentRepliesUseCase,
        showId = showId,
        itemsState = itemsState,
        currentMode = { modeState.value },
        currentUser = { userState.value },
    )

    private var seasonPeopleJob: Job? = null

    init {
        loadData()
        observeData()
    }

    private fun observeData() {
        dataChanges.observe(Kind.History, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                loadData(ignoreErrors = true)
            }
            .launchIn(viewModelScope)
    }

    private fun loadData(ignoreErrors: Boolean = false) {
        viewModelScope.launch {
            try {
                loadingState.update { Loading }

                coroutineScope {
                    val userAsync = async { sessionManager.getProfile() }
                    val showAsync = async {
                        getShowDetailsUseCase.getLocalShow(showId)
                            ?: getShowDetailsUseCase.getShow(showId)
                    }

                    userState.update { userAsync.await() }
                    showState.update { showAsync.await() }
                }

                showState.update {
                    getShowDetailsUseCase.getLocalShow(showId)
                        ?: getShowDetailsUseCase.getShow(showId)
                }

                reactions.loadUserReactions()

                val watched = when {
                    userState.isNotNull() -> {
                        val isLoaded = loadUserProgressUseCase.isShowsLoaded()
                        when {
                            isLoaded -> loadUserProgressUseCase.loadLocalShows()
                            else -> loadUserProgressUseCase.loadShowsProgress()
                        }.firstOrNull {
                            it.showId == showId
                        }
                    }
                    else -> {
                        null
                    }
                }

                val seasons = getSeasonsUseCase.getAllSeasons(
                    showId = showId,
                    initialSeason = destination.initialSeason ?: 1,
                )

                itemsState.update {
                    seasons.copy(
                        seasons = markWatchedSeasons(
                            inputSeasons = seasons.seasons,
                            progress = watched?.seasons,
                        ),
                        selectedSeasonEpisodes = markWatchedEpisodes(
                            inputEpisodes = seasons.selectedSeasonEpisodes,
                            progress = watched?.seasons,
                            checkable = userState.value != null,
                        ),
                    )
                }

                itemsState.value.selectedSeason?.let {
                    rating.loadSeasonUserRating(it)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (!ignoreErrors) {
                        errorState.update { error }
                    }
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    fun loadSeason(season: SeasonItem) {
        if (
            history.loadingEpisode.value.isLoading ||
            history.loadingSeason.value.isLoading ||
            itemsState.value.isSeasonLoading ||
            season.season.number == itemsState.value.selectedSeason?.number
        ) {
            return
        }

        viewModelScope.launch {
            try {
                itemsState.update {
                    it.copy(
                        isSeasonLoading = true,
                        selectedSeason = season.season,
                    )
                }

                val progress = when {
                    userState.isNotNull() -> {
                        when {
                            loadUserProgressUseCase.isShowsLoaded() -> loadUserProgressUseCase.loadLocalShows()
                            else -> loadUserProgressUseCase.loadShowsProgress()
                        }.firstOrNull { it.showId == showId }
                    }

                    else -> {
                        null
                    }
                }

                val episodes = getSeasonsUseCase.getSeasonEpisodes(
                    showId = showId,
                    season = season.season.number,
                )

                itemsState.update {
                    it.copy(
                        selectedSeason = season.season,
                        selectedSeasonEpisodes = markWatchedEpisodes(
                            inputEpisodes = episodes,
                            progress = progress?.seasons,
                            checkable = userState.isNotNull(),
                        ),
                        isSeasonLoading = false,
                    )
                }

                rating.loadSeasonUserRating(season.season)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                    itemsState.update {
                        it.copy(isSeasonLoading = false)
                    }
                }
            }
        }
    }

    fun loadSeasonPeople(
        season: Season,
        clear: Boolean,
    ) {
        if (modeState.value != SeasonsMode.Info) {
            return
        }

        seasonPeopleJob?.cancel()
        seasonPeopleJob = viewModelScope.launch {
            try {
                itemsState.update {
                    if (clear) {
                        it.copy(
                            selectedSeasonCast = EmptyImmutableList,
                            selectedSeasonCrew = EmptyImmutableList,
                            isSeasonPeopleLoading = true,
                        )
                    } else {
                        it.copy(
                            isSeasonPeopleLoading = true,
                        )
                    }
                }

                val people = getSeasonsPeopleUseCase.getCastCrew(
                    showId = showId,
                    season = season.number,
                )

                itemsState.update {
                    it.copy(
                        selectedSeasonCast = people.cast,
                        selectedSeasonCrew = people.crew,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            } finally {
                seasonPeopleJob = null
                itemsState.update {
                    it.copy(
                        isSeasonPeopleLoading = false,
                    )
                }
            }
        }
    }

    fun loadSeasonComments(
        season: Season,
        clear: Boolean,
    ) = comments.loadSeasonComments(season = season, clear = clear)

    fun loadSeasonCommentReplies(commentId: Int) = comments.loadSeasonCommentReplies(commentId)

    fun setCommentsLanguage(language: String?) = comments.setCommentsLanguage(language)

    fun setCommentsFilter(filter: CommentsFilter) = comments.setCommentsFilter(filter)

    fun addToWatched(
        episode: Episode,
        customDate: DateSelectionResult? = null,
    ) {
        if (loadingState.value.isLoading) return
        history.addToWatched(episode, customDate)
    }

    fun addToWatched(
        season: ShowSeasons,
        customDate: DateSelectionResult? = null,
    ) {
        if (loadingState.value.isLoading) return
        history.addToWatched(season, customDate)
    }

    fun removeFromWatched(episode: Episode) {
        if (loadingState.value.isLoading) return
        history.removeFromWatched(episode)
    }

    fun removeFromWatched(season: Season) {
        if (loadingState.value.isLoading) return
        history.removeFromWatched(season)
    }

    fun logFirstReviewCta() {
        analytics.comments.logFirstReviewCta()
    }

    fun logSpoilerReveal() {
        analytics.comments.logSpoilerReveal()
    }

    fun logEpisodeCountReveal() {
        analytics.logSpoilerReveal(MediaType.Show.value)
    }

    fun toggleCommentTranslation(comment: Comment) {
        viewModelScope.launch {
            if (!translationsStore.toggle(comment)) {
                events.emit(OpenExternalTranslation(comment.comment.trim()))
            }
        }
    }

    fun loadSeasonCommentReactions(commentId: Int) = reactions.loadSeasonCommentReactions(commentId)

    fun setSeasonCommentReaction(
        reaction: Reaction,
        commentId: Int,
    ) = reactions.setSeasonCommentReaction(reaction = reaction, commentId = commentId)

    fun setMode(mode: SeasonsMode) {
        modeState.update { mode }
        itemsState.value.selectedSeason?.let {
            loadSeasonPeople(
                season = it,
                clear = false,
            )
            loadSeasonComments(
                season = it,
                clear = false,
            )
        }
    }

    fun addSeasonComment(comment: Comment) {
        itemsState.update { it.addComment(comment) }
    }

    fun updateSeasonComment(comment: Comment) {
        itemsState.update { it.updateComment(comment) }
    }

    fun deleteSeasonComment(commentId: TraktId) {
        itemsState.update { it.deleteComment(commentId) }
    }

    fun addSeasonReply(reply: Comment) {
        itemsState.update { it.addReply(reply) }
    }

    fun deleteSeasonReply(
        parentId: TraktId,
        replyId: TraktId,
    ) {
        itemsState.update { it.deleteReply(parentId = parentId, replyId = replyId) }
    }

    fun setPeopleMode(peopleMode: PeopleMode) {
        peopleModeState.update { peopleMode }
    }

    fun navigateToEpisode(episode: Episode) {
        if (loadingState.value.isLoading ||
            history.loadingEpisode.value.isLoading ||
            history.loadingSeason.value.isLoading
        ) {
            return
        }

        viewModelScope.launch {
            episodeLocalSource.upsertEpisodes(listOf(episode))
            navigateEpisodeState.update {
                Pair(showId, episode)
            }
        }
    }

    fun addSeasonRating(newRating: Int) = rating.addSeasonRating(newRating)

    fun removeSeasonRating() = rating.removeSeasonRating()

    fun setEpisodeRating(
        episode: Episode,
        newRating: Int?,
    ) = episodeRating.setRating(episodeId = episode.ids.trakt, newRating = newRating)

    fun clearInfo() {
        infoState.update { null }
    }

    fun clearNavigation() {
        navigateEpisodeState.update { null }
    }

    fun clearWatchedUntilPrompt() {
        watchedUntilPromptState.update { null }
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        showState,
        userState,
        modeState,
        peopleModeState,
        comments.filter,
        backgroundState,
        itemsState,
        loadingState,
        history.loadingEpisode,
        history.loadingSeason,
        navigateEpisodeState,
        infoState,
        errorState,
        reactions.commentReactions,
        reactions.userReactions,
        rating.rating,
        comments.language,
        translationsStore.translations,
        watchedUntilPromptState,
        episodeRating.ratings,
    ) { state ->
        AllShowSeasonsState(
            show = state[0] as Show?,
            user = state[1] as User?,
            mode = state[2] as SeasonsMode,
            peopleMode = state[3] as PeopleMode,
            commentsMode = state[4] as CommentsFilter,
            backgroundUrl = state[5] as String?,
            items = state[6] as ShowSeasons,
            loading = state[7] as LoadingState,
            loadingEpisode = state[8] as LoadingState,
            loadingSeason = state[9] as LoadingState,
            navigateEpisode = state[10] as Pair<TraktId, Episode>?,
            info = state[11] as StringResource?,
            error = state[12] as Exception?,
            commentReactions = state[13] as ImmutableMap<Int, ReactionsSummary>,
            userReactions = state[14] as ImmutableMap<Int, Reaction?>,
            seasonUserRating = state[15] as AllShowSeasonsState.UserRatingState,
            commentsLanguage = state[16] as String?,
            translations = state[17] as CommentTranslations,
            watchedUntilPrompt = state[18] as Episode?,
            episodeRatings = state[19] as ImmutableMap<TraktId, UserRating>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    val events: Flow<CommentTranslationEvent>
        field = MutableSharedFlow<CommentTranslationEvent>(replay = 0)
}
