package tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers

import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.core.comments.usecases.GetCommentRepliesUseCase
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableSet
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.comments.model.CommentsFilter
import tv.trakt.trakt.core.comments.usecases.GetCommentsLanguageUseCase
import tv.trakt.trakt.core.summary.shows.features.seasons.all.usecases.GetSeasonCommentsUseCase
import tv.trakt.trakt.core.summary.shows.features.seasons.model.SeasonsMode
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons

internal class SeasonCommentsController(
    private val scope: CoroutineScope,
    private val getSeasonCommentsUseCase: GetSeasonCommentsUseCase,
    private val getCommentsLanguageUseCase: GetCommentsLanguageUseCase,
    private val getCommentRepliesUseCase: GetCommentRepliesUseCase,
    private val showId: TraktId,
    private val itemsState: MutableStateFlow<ShowSeasons>,
    private val currentMode: () -> SeasonsMode,
    private val currentUser: () -> User?,
) {
    private val commentsFilterState = MutableStateFlow(CommentsFilter.Popular)
    private val commentsLanguageState = MutableStateFlow<String?>(null)

    private var seasonCommentsJob: Job? = null
    private var seasonRepliesJob: Job? = null

    val filter = commentsFilterState.asStateFlow()
    val language = commentsLanguageState.asStateFlow()

    fun loadSeasonComments(
        season: Season,
        clear: Boolean,
    ) {
        if (currentMode() != SeasonsMode.Reviews) {
            return
        }

        seasonCommentsJob?.cancel()
        seasonCommentsJob = scope.launch {
            try {
                itemsState.update {
                    if (clear) {
                        it.copy(
                            selectedSeasonComments = EmptyImmutableList,
                            selectedSeasonReplies = persistentMapOf(),
                            selectedSeasonRepliesLoading = EmptyImmutableSet,
                            isSeasonCommentsLoading = true,
                        )
                    } else {
                        it.copy(
                            isSeasonCommentsLoading = true,
                        )
                    }
                }

                val comments = getSeasonCommentsUseCase.getComments(
                    showId = showId,
                    season = season.number,
                    user = currentUser(),
                    filter = commentsFilterState.value,
                    language = loadCommentsLanguage(),
                )

                itemsState.update {
                    it.copy(
                        selectedSeasonComments = comments,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            } finally {
                seasonCommentsJob = null
                itemsState.update {
                    it.copy(
                        isSeasonCommentsLoading = false,
                    )
                }
            }
        }
    }

    fun loadSeasonCommentReplies(commentId: Int) {
        // Already loading replies.
        if (seasonRepliesJob?.isActive == true) {
            return
        }

        // Replies already loaded for this comment: collapse them.
        if (itemsState.value.selectedSeasonReplies.containsKey(commentId)) {
            itemsState.update {
                val mutable = it.selectedSeasonReplies.toMutableMap()
                mutable.remove(commentId)
                it.copy(selectedSeasonReplies = mutable.toImmutableMap())
            }
            return
        }

        seasonRepliesJob = scope.launch {
            try {
                itemsState.update {
                    val mutable = it.selectedSeasonRepliesLoading.toMutableSet()
                    mutable.add(commentId)
                    it.copy(selectedSeasonRepliesLoading = mutable.toImmutableSet())
                }

                val replies = getCommentRepliesUseCase.getCommentReplies(commentId)

                itemsState.update {
                    val mutable = it.selectedSeasonReplies.toMutableMap()
                    mutable[commentId] = replies
                    it.copy(selectedSeasonReplies = mutable.toImmutableMap())
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            } finally {
                seasonRepliesJob = null
                itemsState.update {
                    val mutable = it.selectedSeasonRepliesLoading.toMutableSet()
                    mutable.remove(commentId)
                    it.copy(selectedSeasonRepliesLoading = mutable.toImmutableSet())
                }
            }
        }
    }

    private suspend fun loadCommentsLanguage(): String? {
        val language = getCommentsLanguageUseCase.getLanguage()
        commentsLanguageState.update { language }
        return language
    }

    fun setCommentsLanguage(language: String?) {
        if (itemsState.value.isSeasonCommentsLoading || commentsLanguageState.value == language) {
            return
        }

        scope.launch {
            getCommentsLanguageUseCase.setLanguage(language)
            commentsLanguageState.update { language }
            itemsState.value.selectedSeason?.let {
                loadSeasonComments(
                    season = it,
                    clear = true,
                )
            }
        }
    }

    fun setCommentsFilter(filter: CommentsFilter) {
        if (commentsFilterState.value == filter) {
            return
        }

        commentsFilterState.update { filter }
        itemsState.value.selectedSeason?.let {
            loadSeasonComments(
                season = it,
                clear = true,
            )
        }
    }
}
