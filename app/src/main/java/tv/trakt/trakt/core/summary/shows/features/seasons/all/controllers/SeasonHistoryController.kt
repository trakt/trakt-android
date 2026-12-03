package tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons.Helpers.markWatchedEpisodes
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons.Helpers.markWatchedSeasons
import tv.trakt.trakt.core.sync.usecases.UpdateEpisodeHistoryUseCase
import tv.trakt.trakt.resources.R

internal class SeasonHistoryController(
    private val scope: CoroutineScope,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val updateEpisodeHistoryUseCase: UpdateEpisodeHistoryUseCase,
    private val sessionManager: SessionManager,
    private val analytics: Analytics,
    private val showId: TraktId,
    private val origin: ChangeOrigin,
    private val itemsState: MutableStateFlow<ShowSeasons>,
    private val onInfo: (StringResource) -> Unit,
    private val onError: (Exception) -> Unit,
    private val onWatchedUntilPrompt: (Episode) -> Unit,
) {
    private val loadingEpisodeState = MutableStateFlow<LoadingState>(LoadingState.Idle)
    private val loadingSeasonState = MutableStateFlow<LoadingState>(LoadingState.Idle)

    val loadingEpisode = loadingEpisodeState.asStateFlow()
    val loadingSeason = loadingSeasonState.asStateFlow()

    fun addToWatched(
        episode: Episode,
        customDate: DateSelectionResult? = null,
    ) {
        if (loadingEpisodeState.value.isLoading ||
            loadingSeasonState.value.isLoading
        ) {
            return
        }

        val promptWatchedUntil = itemsState.value.shouldPromptWatchedUntil(episode)

        scope.launch {
            if (!sessionManager.isAuthenticated()) return@launch

            try {
                loadingEpisodeState.update { Loading }
                setLoadingEpisode(episode)

                updateEpisodeHistoryUseCase.addToHistory(
                    episodeId = episode.ids.trakt,
                    customDate = customDate,
                    origin = origin,
                )
                val progress = loadUserProgressUseCase.loadLocalShows()
                    .firstOrNull { it.showId == showId }

                itemsState.update {
                    it.copy(
                        seasons = markWatchedSeasons(
                            inputSeasons = it.seasons,
                            progress = progress?.seasons,
                        ),
                        selectedSeasonEpisodes = markWatchedEpisodes(
                            inputEpisodes = itemsState.value.selectedSeasonEpisodes,
                            progress = progress?.seasons,
                            checkable = true,
                        ),
                    )
                }

                if (promptWatchedUntil) {
                    onWatchedUntilPrompt(episode)
                }

                onInfo(DynamicStringResource(R.string.text_info_history_added))
                analytics.progress.logAddWatchedMedia(
                    mediaType = "episode",
                    source = "all_show_seasons_screen",
                    date = customDate?.analyticsStrings,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingEpisodeState.update { Done }
            }
        }
    }

    fun addToWatched(
        season: ShowSeasons,
        customDate: DateSelectionResult? = null,
    ) {
        if (loadingEpisodeState.value.isLoading ||
            loadingSeasonState.value.isLoading
        ) {
            return
        }

        scope.launch {
            if (!sessionManager.isAuthenticated()) return@launch

            try {
                loadingSeasonState.update { Loading }

                val episodesToAdd = season.selectedSeasonEpisodes
                    .filter { !it.isWatched && it.episode.isReleased }
                    .map { it.episode.ids.trakt }

                updateEpisodeHistoryUseCase.addToHistory(
                    episodeIds = episodesToAdd,
                    customDate = customDate,
                    origin = origin,
                )
                val progress = loadUserProgressUseCase.loadLocalShows()
                    .firstOrNull { it.showId == showId }

                itemsState.update {
                    it.copy(
                        seasons = markWatchedSeasons(
                            inputSeasons = it.seasons,
                            progress = progress?.seasons,
                        ),
                        selectedSeasonEpisodes = markWatchedEpisodes(
                            inputEpisodes = itemsState.value.selectedSeasonEpisodes,
                            progress = progress?.seasons,
                            checkable = true,
                        ),
                    )
                }

                onInfo(DynamicStringResource(R.string.text_info_history_added))
                analytics.progress.logAddWatchedMedia(
                    mediaType = "season",
                    source = "all_show_seasons_screen",
                    date = customDate?.analyticsStrings,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingSeasonState.update { Done }
            }
        }
    }

    fun removeFromWatched(episode: Episode) {
        if (loadingEpisodeState.value.isLoading ||
            loadingSeasonState.value.isLoading
        ) {
            return
        }

        scope.launch {
            if (!sessionManager.isAuthenticated()) return@launch

            try {
                loadingEpisodeState.update { Loading }
                setLoadingEpisode(episode)

                updateEpisodeHistoryUseCase.removeEpisodeFromHistory(
                    episodeId = episode.ids.trakt.value,
                    origin = origin,
                )
                val progress = loadUserProgressUseCase.loadLocalShows()
                    .firstOrNull { it.showId == showId }

                itemsState.update {
                    it.copy(
                        seasons = markWatchedSeasons(
                            inputSeasons = it.seasons,
                            progress = progress?.seasons,
                        ),
                        selectedSeasonEpisodes = markWatchedEpisodes(
                            inputEpisodes = itemsState.value.selectedSeasonEpisodes,
                            progress = progress?.seasons,
                            checkable = true,
                        ),
                    )
                }

                onInfo(DynamicStringResource(R.string.text_info_history_removed))
                analytics.progress.logRemoveWatchedMedia(
                    mediaType = "episode",
                    source = "all_show_seasons_screen",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingEpisodeState.update { Done }
            }
        }
    }

    fun removeFromWatched(season: Season) {
        if (loadingEpisodeState.value.isLoading ||
            loadingSeasonState.value.isLoading
        ) {
            return
        }

        scope.launch {
            if (!sessionManager.isAuthenticated()) return@launch

            try {
                loadingSeasonState.update { Loading }

                updateEpisodeHistoryUseCase.removeSeasonFromHistory(
                    seasonId = season.ids.trakt.value,
                    origin = origin,
                )
                val progress = loadUserProgressUseCase.loadLocalShows()
                    .firstOrNull { it.showId == showId }

                itemsState.update {
                    it.copy(
                        seasons = markWatchedSeasons(
                            inputSeasons = it.seasons,
                            progress = progress?.seasons,
                        ),
                        selectedSeasonEpisodes = markWatchedEpisodes(
                            inputEpisodes = itemsState.value.selectedSeasonEpisodes,
                            progress = progress?.seasons,
                            checkable = true,
                        ),
                    )
                }

                onInfo(DynamicStringResource(R.string.text_info_history_removed))
                analytics.progress.logRemoveWatchedMedia(
                    mediaType = "season",
                    source = "all_show_seasons_screen",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    onError(error)
                    Timber.recordError(error)
                }
            } finally {
                loadingSeasonState.update { Done }
            }
        }
    }

    private suspend fun setLoadingEpisode(episode: Episode) {
        itemsState.update {
            it.copy(
                selectedSeasonEpisodes = it.selectedSeasonEpisodes
                    .asyncMap { e ->
                        e.copy(isLoading = episode.ids.trakt == e.episode.ids.trakt)
                    }.toImmutableList(),
            )
        }
    }
}
