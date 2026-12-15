package tv.trakt.trakt.core.summary.episodes.features.season

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.sync.model.ProgressItem
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.core.user.usecases.spoilers.GetSpoilerStateUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.core.summary.episodes.features.season.usecases.GetEpisodeSeasonUseCase
import tv.trakt.trakt.core.summary.episodes.features.season.usecases.HasSkippedEpisodesUseCase
import tv.trakt.trakt.core.summary.shows.features.seasons.model.EpisodeItem
import tv.trakt.trakt.core.sync.usecases.UpdateEpisodeHistoryUseCase
import tv.trakt.trakt.resources.R
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
internal class EpisodeSeasonViewModel(
    private val show: Show,
    private val episode: Episode,
    private val getSeasonDetailsUseCase: GetEpisodeSeasonUseCase,
    private val hasSkippedEpisodesUseCase: HasSkippedEpisodesUseCase,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val updateEpisodeHistoryUseCase: UpdateEpisodeHistoryUseCase,
    private val dataChanges: DataChanges,
    private val sessionManager: SessionManager,
    private val getSpoilerStateUseCase: GetSpoilerStateUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = EpisodeSeasonState()
    private val origin = ChangeOrigin.unique()

    private val showState = MutableStateFlow(show)
    private val episodeState = MutableStateFlow(episode)
    private val seasonNumberState = MutableStateFlow(episode.season)
    private val episodesState = MutableStateFlow(initialState.episodes)
    private val seasonsState = MutableStateFlow(initialState.seasons)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val loadingEpisodeState = MutableStateFlow(initialState.loadingEpisode)
    private val infoState = MutableStateFlow(initialState.info)
    private val errorState = MutableStateFlow(initialState.error)
    private val watchedUntilPromptState = MutableStateFlow(initialState.watchedUntilPrompt)
    private val spoilersHiddenState = MutableStateFlow(initialState.spoilersHidden)

    private var loadJob: Job? = null

    init {
        loadData()
        loadSeasons()
        observeData()
        observeSpoilers()
    }

    private fun observeSpoilers() {
        getSpoilerStateUseCase.observeEnabled()
            .onEach { enabled -> spoilersHiddenState.update { enabled } }
            .launchIn(viewModelScope)
    }

    private fun observeData() {
        dataChanges.observe(Kind.History, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                loadData(ignoreErrors = true)
            }
            .launchIn(viewModelScope)
    }

    private fun loadSeasons() {
        viewModelScope.launch {
            try {
                val seasons = getSeasonDetailsUseCase.getSeasonNumbers(
                    showId = show.ids.trakt,
                    includeSpecials = true,
                )
                seasonsState.update { seasons.toImmutableList() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadData(ignoreErrors: Boolean = false): Job {
        loadJob?.cancel()
        return viewModelScope.launch {
            try {
                val seasonNumber = seasonNumberState.value
                loadingState.update { Loading }
                val authenticated = sessionManager.isAuthenticated()

                val episodesAsync = async {
                    try {
                        return@async getSeasonDetailsUseCase.getSeasonEpisodes(
                            showId = show.ids.trakt,
                            seasonNumber = seasonNumber,
                        )
                    } catch (error: Exception) {
                        error.rethrowCancellation {
                            Timber.recordError(error)
                        }
                        EmptyImmutableList
                    }
                }

                val watchedAsync = async {
                    if (!authenticated) {
                        return@async null
                    }
                    return@async try {
                        when {
                            loadUserProgressUseCase.isShowsLoaded() -> {
                                loadUserProgressUseCase.loadLocalShows()
                            }
                            else -> {
                                loadUserProgressUseCase.loadShowsProgress()
                            }
                        }.firstOrNull {
                            it.showId == show.ids.trakt
                        }
                    } catch (error: Exception) {
                        error.rethrowCancellation {
                            Timber.recordError(error)
                        }
                        null
                    }
                }

                val episodes = episodesAsync.await()
                val watched = watchedAsync.await()

                val markedEpisodes = markWatchedEpisodes(
                    inputEpisodes = episodes,
                    progress = watched?.seasons
                        ?.firstOrNull { it.number == seasonNumber }
                        ?.episodes,
                    checkable = authenticated,
                )

                episodesState.update { markedEpisodes.toImmutableList() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (!ignoreErrors) {
                        errorState.update { error }
                    }
                    Timber.recordError(error)
                }
            } finally {
                if (isActive) {
                    loadingState.update { Done }
                }
            }
        }.also { loadJob = it }
    }

    fun setEpisode(episode: Episode) {
        episodeState.update { episode }
        if (episode.season != seasonNumberState.value) {
            seasonNumberState.update { episode.season }
            loadData()
        }
    }

    fun selectSeason(seasonNumber: Int) {
        if (seasonNumber == seasonNumberState.value) {
            return
        }

        seasonNumberState.update { seasonNumber }
        val job = loadData()
        viewModelScope.launch {
            job.join()
            if (seasonNumberState.value == seasonNumber) {
                episodesState.value.firstOrNull()?.let {
                    eventsFlow.emit(it.episode)
                }
            }
        }
    }

    fun addToWatched(
        episodeToAdd: Episode,
        customDate: DateSelectionResult? = null,
    ) {
        if (loadingState.value.isLoading || loadingEpisodeState.value.isLoading) {
            return
        }

        val seasonEpisodes = episodesState.value
        val wasWatched = seasonEpisodes
            .firstOrNull { it.episode.ids.trakt == episodeToAdd.ids.trakt }
            ?.isWatched == true

        viewModelScope.launch {
            val authenticated = sessionManager.isAuthenticated()
            if (!authenticated) {
                return@launch
            }

            try {
                loadingEpisodeState.update { Loading }
                setLoadingEpisode(episodeToAdd)

                updateEpisodeHistoryUseCase.addToHistory(
                    episodeId = episodeToAdd.ids.trakt,
                    customDate = customDate,
                    origin = origin,
                )
                val progress = loadUserProgressUseCase.loadLocalShows()
                    .firstOrNull {
                        it.showId == show.ids.trakt
                    }

                episodesState.update {
                    markWatchedEpisodes(
                        inputEpisodes = episodesState.value,
                        progress = progress?.seasons
                            ?.firstOrNull { season -> season.number == seasonNumberState.value }
                            ?.episodes,
                        checkable = true,
                    )
                }

                if (!wasWatched) {
                    promptWatchedUntil(episodeToAdd, seasonEpisodes, progress)
                }

                infoState.update {
                    DynamicStringResource(R.string.text_info_history_added)
                }
                analytics.progress.logAddWatchedMedia(
                    mediaType = "episode",
                    source = "episode_season_view",
                    date = customDate?.analyticsStrings,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingEpisodeState.update { Done }
            }
        }
    }

    fun removeFromWatched(episodeToRemove: Episode) {
        if (loadingState.value.isLoading || loadingEpisodeState.value.isLoading) {
            return
        }

        viewModelScope.launch {
            val authenticated = sessionManager.isAuthenticated()
            if (!authenticated) {
                return@launch
            }

            try {
                loadingEpisodeState.update { Loading }
                setLoadingEpisode(episodeToRemove)

                updateEpisodeHistoryUseCase.removeEpisodeFromHistory(
                    episodeId = episodeToRemove.ids.trakt.value,
                    origin = origin,
                )
                val progress = loadUserProgressUseCase.loadLocalShows()
                    .firstOrNull {
                        it.showId == show.ids.trakt
                    }

                episodesState.update {
                    markWatchedEpisodes(
                        inputEpisodes = episodesState.value,
                        progress = progress?.seasons
                            ?.firstOrNull { season -> season.number == seasonNumberState.value }
                            ?.episodes,
                        checkable = true,
                    )
                }

                infoState.update {
                    DynamicStringResource(R.string.text_info_history_removed)
                }
                analytics.progress.logRemoveWatchedMedia(
                    mediaType = "episode",
                    source = "episode_season_view",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingEpisodeState.update { Done }
            }
        }
    }

    private suspend fun promptWatchedUntil(
        episodeToAdd: Episode,
        seasonEpisodes: List<EpisodeItem>,
        progress: ProgressItem.ShowItem?,
    ) {
        try {
            val hasSkipped = hasSkippedEpisodesUseCase.hasSkippedEpisodes(
                showId = show.ids.trakt,
                episode = episodeToAdd,
                seasonEpisodes = seasonEpisodes,
                progress = progress,
            )
            if (hasSkipped) {
                watchedUntilPromptState.update { episodeToAdd }
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    private suspend fun setLoadingEpisode(episodeToSet: Episode) {
        episodesState.update {
            it.asyncMap { e ->
                e.copy(
                    isLoading = (episodeToSet.ids.trakt == e.episode.ids.trakt),
                )
            }.toImmutableList()
        }
    }

    private suspend fun markWatchedEpisodes(
        inputEpisodes: List<EpisodeItem>,
        progress: ImmutableList<ProgressItem.ShowItem.Episode>?,
        checkable: Boolean,
    ): ImmutableList<EpisodeItem> {
        return inputEpisodes
            .asyncMap { item ->
                item.copy(
                    isLoading = false,
                    isCheckable = checkable,
                    isWatched = progress
                        ?.any { ep -> ep.id == item.episode.ids.trakt } == true,
                )
            }.toImmutableList()
    }

    fun clearInfo() {
        infoState.update { null }
    }

    fun clearWatchedUntilPrompt() {
        watchedUntilPromptState.update { null }
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        episodeState,
        showState,
        episodesState,
        loadingState,
        loadingEpisodeState,
        infoState,
        errorState,
        watchedUntilPromptState,
        spoilersHiddenState,
        seasonsState,
    ) { state ->
        EpisodeSeasonState(
            episode = state[0] as Episode,
            show = state[1] as Show,
            episodes = state[2] as ImmutableList<EpisodeItem>,
            loading = state[3] as LoadingState,
            loadingEpisode = state[4] as LoadingState,
            info = state[5] as StringResource?,
            error = state[6] as Exception?,
            watchedUntilPrompt = state[7] as Episode?,
            spoilersHidden = state[8] as Boolean,
            seasons = state[9] as ImmutableList<Int>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    private val eventsFlow = MutableSharedFlow<Episode>(replay = 0)
    val events = eventsFlow.asSharedFlow()
}
