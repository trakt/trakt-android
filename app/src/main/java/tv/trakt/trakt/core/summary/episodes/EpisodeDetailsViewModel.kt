package tv.trakt.trakt.core.summary.episodes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.data.local.EpisodeLocalSource
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.MediaType.Episode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.SeasonEpisode
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.summary.episodes.EpisodeDetailsState.UserRatingsState
import tv.trakt.trakt.core.summary.episodes.delegates.EpisodeTabsDelegate
import tv.trakt.trakt.core.summary.episodes.delegates.EpisodeUserRatingDelegate
import tv.trakt.trakt.core.summary.episodes.features.actors.usecases.GetEpisodeDirectorUseCase
import tv.trakt.trakt.core.summary.episodes.features.socials.GetEpisodeSocialsUseCase
import tv.trakt.trakt.core.summary.episodes.model.AdjacentEpisodes
import tv.trakt.trakt.core.summary.episodes.model.EpisodeDetailsMode
import tv.trakt.trakt.core.summary.episodes.navigation.EpisodeDetailsDestination
import tv.trakt.trakt.core.summary.episodes.navigation.setEpisodeDetails
import tv.trakt.trakt.core.summary.episodes.usecases.GetEpisodeDetailsUseCase
import tv.trakt.trakt.core.summary.episodes.usecases.GetEpisodeRatingsUseCase
import tv.trakt.trakt.core.summary.shows.usecases.GetShowDetailsUseCase
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity
import tv.trakt.trakt.core.summary.ui.people.PeopleMode
import tv.trakt.trakt.core.sync.usecases.UpdateEpisodeHistoryUseCase
import tv.trakt.trakt.resources.R
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
internal class EpisodeDetailsViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val getShowDetailsUseCase: GetShowDetailsUseCase,
    private val getEpisodeDetailsUseCase: GetEpisodeDetailsUseCase,
    private val getEpisodeDirectorUseCase: GetEpisodeDirectorUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val getEpisodeSocialsUseCase: GetEpisodeSocialsUseCase,
    private val getRatingsUseCase: GetEpisodeRatingsUseCase,
    private val loadProgressUseCase: LoadUserProgressUseCase,
    private val updateHistoryUseCase: UpdateEpisodeHistoryUseCase,
    private val dataChanges: DataChanges,
    private val episodeLocalSource: EpisodeLocalSource,
    private val sessionManager: SessionManager,
    private val checkInManager: CheckInManager,
    private val analytics: Analytics,
    ratingsFactory: EpisodeUserRatingDelegate.Factory,
    tabsFactory: EpisodeTabsDelegate.Factory,
) : ViewModel() {
    private val initialState = EpisodeDetailsState()
    private val origin = ChangeOrigin.unique()
    private val destination = savedStateHandle.toRoute<EpisodeDetailsDestination>()

    private val showId = destination.showId.toTraktId()
    private var episodeId = destination.episodeId.toTraktId()

    private var seasonEpisode = SeasonEpisode(
        season = destination.season,
        episode = destination.episode,
    )

    private val showState = MutableStateFlow(initialState.show)
    private val episodeState = MutableStateFlow(initialState.episode)
    private val episodeRatingsState = MutableStateFlow(initialState.episodeRatings)
    private val episodeProgressState = MutableStateFlow(initialState.episodeProgress)
    private val episodeCreatorState = MutableStateFlow(initialState.episodeCreator)
    private val episodeTranslationState = MutableStateFlow(initialState.episodeTranslation)
    private val episodeSocialsState = MutableStateFlow(initialState.episodeSocials)
    private val modeState = MutableStateFlow(initialState.mode)
    private val peopleModeState = MutableStateFlow(initialState.peopleMode)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val loadingProgressState = MutableStateFlow(initialState.loadingProgress)
    private val infoState = MutableStateFlow(initialState.info)
    private val errorState = MutableStateFlow(initialState.error)
    private val userState = MutableStateFlow(initialState.user)

    private val ratings = ratingsFactory.create(
        scope = viewModelScope,
        episodeId = { episodeId },
        origin = origin,
    )

    private var episodeJob = SupervisorJob(viewModelScope.coroutineContext[Job])
    private val episodeScope: CoroutineScope
        get() = CoroutineScope(viewModelScope.coroutineContext + episodeJob)

    private val tabs = tabsFactory.create(
        scope = viewModelScope,
        showId = showId,
    )

    init {
        observeUser()
        loadData()
        loadProgressData()
        ratings.load()
        loadCreator()
        tabs.load(seasonEpisode)

        observeData()
        observeCheckIn()
        observeRatings()

        analytics.logScreenView(
            screenName = "episode_details",
        )
    }

    private fun observeRatings() {
        dataChanges.observe(Kind.Ratings, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                ratings.refresh()
            }
            .launchIn(viewModelScope)
    }

    private fun observeData() {
        dataChanges.observe(Kind.History, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                loadProgressData(
                    ignoreErrors = true,
                )
            }
            .launchIn(viewModelScope)
    }

    private fun observeCheckIn() {
        dataChanges.observe(Kind.CheckIn, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                loadProgressData(
                    ignoreErrors = true,
                    force = true,
                )
            }
            .launchIn(viewModelScope)
    }

    private fun observeUser() {
        sessionManager.observeProfile()
            .distinctUntilChanged()
            .onEach { user -> userState.update { user } }
            .catch { error -> Timber.recordError(error) }
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        episodeScope.launch {
            try {
                val showAsync = async { getShowDetailsUseCase.getLocalShow(showId) }
                val episodeAsync = async { getEpisodeDetailsUseCase.getLocalEpisode(episodeId) }

                var show = showAsync.await()
                var episode = episodeAsync.await()

                if (episode == null || show == null) {
                    loadingState.update { Loading }
                }

                if (show == null) {
                    show = getShowDetailsUseCase.getShow(
                        showId = showId,
                    )
                }
                showState.update { show }

                if (episode == null) {
                    episode = getEpisodeDetailsUseCase.getEpisode(
                        showId = showId,
                        seasonEpisode = seasonEpisode,
                    )
                }
                episodeState.update { episode }

                loadTranslations()
                loadRatings(episode)
                loadSocials(episode)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    private fun loadTranslations() {
        episodeScope.launch {
            try {
                episodeTranslationState.update {
                    getLocalizedTitlesUseCase.getEpisodeTranslation(
                        episodeId = episodeId,
                        showId = showId,
                        seasonEpisode = seasonEpisode,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadProgressData(
        ignoreErrors: Boolean = false,
        force: Boolean = false,
    ) {
        episodeScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingProgressState.update { Loading }

                if (force || !loadProgressUseCase.isShowsLoaded()) {
                    loadProgressUseCase.loadShowsProgress()
                }

                val progress = loadProgressUseCase.loadLocalShows()
                    .firstOrNull {
                        it.showId == showId
                    }?.seasons?.firstOrNull {
                        it.number == seasonEpisode.season
                    }?.episodes?.firstOrNull {
                        it.id == episodeId
                    }

                episodeProgressState.update {
                    EpisodeDetailsState.ProgressState(plays = progress?.plays?.size)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (!ignoreErrors) {
                        errorState.update { error }
                    }
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
            }
        }
    }

    private fun loadSocials(episode: Episode?) {
        if (episode == null) {
            return
        }
        episodeScope.launch {
            try {
                episodeSocialsState.update {
                    getEpisodeSocialsUseCase.getSocials(
                        showId = showId,
                        season = episode.season,
                        episode = episode.number,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadRatings(episode: Episode?) {
        if (episode?.isReleased != true) {
            // Don't load ratings for unreleased episodes
            return
        }
        episodeScope.launch {
            try {
                episodeRatingsState.update {
                    getRatingsUseCase.getExternalRatings(
                        showId = showId,
                        season = episode.season,
                        episode = episode.number,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadCreator() {
        episodeScope.launch {
            try {
                episodeCreatorState.update {
                    getEpisodeDirectorUseCase.getDirector(
                        showId = showId,
                        seasonEpisode = seasonEpisode,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    episodeCreatorState.update { null }
                    Timber.recordError(error)
                }
            }
        }
    }

    fun addToCheckIn() {
        if (isLoading()) {
            return
        }

        viewModelScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                loadingProgressState.update { Loading }

                checkInManager.startEpisode(
                    showId = showId,
                    seasonEpisode = seasonEpisode,
                    origin = origin,
                )

                val progress = loadProgressUseCase.loadShowsProgress()
                    .firstOrNull {
                        it.showId == showId
                    }?.seasons?.firstOrNull {
                        it.number == seasonEpisode.season
                    }?.episodes?.firstOrNull {
                        it.id == episodeId
                    }

                episodeProgressState.update { state ->
                    state?.copy(plays = progress?.plays?.size)
                }

                analytics.progress.logAddWatchedMedia(
                    mediaType = "episode",
                    source = "episode_details",
                    date = "checkin",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
            }
        }
    }

    // History

    fun addToWatched(customDate: DateSelectionResult? = null) {
        if (isLoading()) {
            return
        }
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingProgressState.update { Loading }

                val response = updateHistoryUseCase.addToHistory(
                    episodeId = episodeId,
                    customDate = customDate,
                    origin = origin,
                )

                val progress = loadProgressUseCase.loadLocalShows()
                    .firstOrNull {
                        it.showId == showId
                    }?.seasons?.firstOrNull {
                        it.number == seasonEpisode.season
                    }?.episodes?.firstOrNull {
                        it.id == episodeId
                    }

                episodeProgressState.update { state ->
                    state?.copy(plays = progress?.plays?.size)
                }

                if (response.added.episodes != 0) {
                    infoState.update { DynamicStringResource(R.string.text_info_history_added) }
                }

                analytics.progress.logAddWatchedMedia(
                    mediaType = "episode",
                    source = "episode_details",
                    date = customDate?.analyticsStrings,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.d(error, "Failed to add movie to history")
                }
            } finally {
                loadingProgressState.update { Done }
            }
        }
    }

    fun removeFromWatched() {
        if (isLoading()) {
            return
        }
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                loadingProgressState.update { Loading }

                updateHistoryUseCase.removeEpisodeFromHistory(
                    episodeId = episodeId.value,
                    origin = origin,
                )

                episodeProgressState.update { state ->
                    state?.copy(plays = 0)
                }

                infoState.update {
                    DynamicStringResource(R.string.text_info_history_removed)
                }
                analytics.progress.logRemoveWatchedMedia(
                    mediaType = "episode",
                    source = "episode_details",
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingProgressState.update { Done }
            }
        }
    }

    fun addRating(newRating: Int) {
        ratings.addRating(newRating)
    }

    fun removeRating() {
        ratings.removeRating()
    }

    // Misc

    fun selectEpisode(episode: Episode) {
        if (episode.ids.trakt == episodeId) {
            return
        }

        episodeJob.cancel()
        episodeJob = SupervisorJob(viewModelScope.coroutineContext[Job])

        episodeId = episode.ids.trakt
        seasonEpisode = SeasonEpisode(season = episode.season, episode = episode.number)
        savedStateHandle.setEpisodeDetails(episode)

        episodeCreatorState.update { null }
        episodeState.update { episode }
        episodeRatingsState.update { null }
        episodeProgressState.update { null }
        episodeTranslationState.update { null }
        episodeSocialsState.update { null }
        errorState.update { null }

        viewModelScope.launch {
            episodeLocalSource.upsertEpisodes(listOf(episode))
            loadData()
        }
        loadProgressData()
        ratings.load()
        loadCreator()
        tabs.load(seasonEpisode)

        analytics.logEpisodeSwitch()
    }

    fun setMode(mode: EpisodeDetailsMode) {
        if (modeState.value == mode) {
            return
        }
        modeState.update { mode }
        analytics.logEpisodeTab(mode.name.lowercase())
    }

    fun setPeopleMode(mode: PeopleMode) {
        peopleModeState.update { mode }
    }

    fun clearInfo() {
        infoState.update { null }
    }

    private fun isLoading(): Boolean {
        return showState.value == null ||
            loadingState.value.isLoading ||
            loadingProgressState.value.isLoading
    }

    fun logShare() {
        analytics.logShare(source = "episode", type = null)
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        showState,
        episodeState,
        episodeRatingsState,
        ratings.userRating,
        episodeProgressState,
        episodeCreatorState,
        episodeTranslationState,
        episodeSocialsState,
        loadingState,
        loadingProgressState,
        infoState,
        errorState,
        userState,
        tabs.adjacentEpisodes,
        tabs.info,
        modeState,
        peopleModeState,
    ) { state ->
        EpisodeDetailsState(
            show = state[0] as Show?,
            episode = state[1] as Episode?,
            episodeRatings = state[2] as ExternalRating?,
            episodeUserRating = state[3] as UserRatingsState?,
            episodeProgress = state[4] as EpisodeDetailsState.ProgressState?,
            episodeCreator = state[5] as Person?,
            episodeTranslation = state[6] as MediaTranslation?,
            episodeSocials = state[7] as ImmutableList<MediaSocialActivity>?,
            loading = state[8] as LoadingState,
            loadingProgress = state[9] as LoadingState,
            info = state[10] as StringResource?,
            error = state[11] as Exception?,
            user = state[12] as User?,
            adjacentEpisodes = state[13] as AdjacentEpisodes,
            infoTab = state[14] as EpisodeDetailsState.InfoState,
            mode = state[15] as EpisodeDetailsMode,
            peopleMode = state[16] as PeopleMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
