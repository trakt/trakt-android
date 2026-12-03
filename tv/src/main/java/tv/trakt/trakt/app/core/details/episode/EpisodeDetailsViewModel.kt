@file:OptIn(FlowPreview::class)

package tv.trakt.trakt.app.core.details.episode

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import tv.trakt.trakt.app.core.details.episode.EpisodeDetailsState.HistoryState
import tv.trakt.trakt.app.core.details.episode.EpisodeDetailsState.StreamingsState
import tv.trakt.trakt.app.core.details.episode.delegates.EpisodeHistoryDelegate
import tv.trakt.trakt.app.core.details.episode.delegates.EpisodeUserRatingDelegate
import tv.trakt.trakt.app.core.details.episode.navigation.EpisodeDestination
import tv.trakt.trakt.app.core.details.episode.usecases.GetCastCrewUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetCommentsUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetEpisodeDetailsUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetEpisodeSeasonUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetExternalRatingsUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.streamings.GetPlexUseCase
import tv.trakt.trakt.app.core.details.ratings.UserRatingState
import tv.trakt.trakt.app.core.details.show.usecases.GetRelatedShowsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetShowDetailsUseCase
import tv.trakt.trakt.app.core.plex.usecase.DropPlaybackUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.streamings.model.StreamingsRequest
import tv.trakt.trakt.common.core.streamings.usecase.GetPriorityStreamingUseCase
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.core.tutorials.TutorialsManager
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.firebase.inappreview.RequestAppReviewUseCase
import tv.trakt.trakt.common.helpers.StaticStringResource
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.CastPerson
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.Ids
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SeasonEpisode
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.toTraktId
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

internal class EpisodeDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val sessionManager: SessionManager,
    private val tutorialsManager: TutorialsManager,
    private val getShowDetailsUseCase: GetShowDetailsUseCase,
    private val getEpisodeDetailsUseCase: GetEpisodeDetailsUseCase,
    private val getExternalRatingsUseCase: GetExternalRatingsUseCase,
    private val getStreamingsUseCase: GetPriorityStreamingUseCase,
    private val getPlexUseCase: GetPlexUseCase,
    private val dropPlaybackUseCase: DropPlaybackUseCase,
    private val getCastCrewUseCase: GetCastCrewUseCase,
    private val getCommentsUseCase: GetCommentsUseCase,
    private val getRelatedShowsUseCase: GetRelatedShowsUseCase,
    private val getSeasonUseCase: GetEpisodeSeasonUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val appReviewUseCase: RequestAppReviewUseCase,
    private val dataChanges: DataChanges,
    historyFactory: EpisodeHistoryDelegate.Factory,
    ratingsFactory: EpisodeUserRatingDelegate.Factory,
) : ViewModel() {
    private val initialState = EpisodeDetailsState()
    private val origin = ChangeOrigin.unique()

    private val userState = MutableStateFlow(initialState.user)
    private val showDetailsState = MutableStateFlow(initialState.showDetails)
    private val episodeDetailsState = MutableStateFlow(initialState.episodeDetails)
    private val episodeRatingsState = MutableStateFlow(initialState.episodeRatings)
    private val episodeCastState = MutableStateFlow(initialState.episodeCast)
    private val episodeStreamingsState = MutableStateFlow(initialState.episodeStreamings)
    private val episodeRelatedState = MutableStateFlow(initialState.episodeRelated)
    private val episodeCommentsState = MutableStateFlow(initialState.episodeComments)
    private val episodeSeasonState = MutableStateFlow(initialState.episodeSeason)
    private val episodeTranslationState = MutableStateFlow(initialState.episodeTranslation)
    private val loadingState = MutableStateFlow(initialState.isLoading)
    private val reviewState = MutableStateFlow(initialState.isReviewRequest)
    private val snackMessageState = MutableStateFlow(initialState.snackMessage)

    private val destination = savedStateHandle.toRoute<EpisodeDestination>()

    private val history = historyFactory.create(
        scope = viewModelScope,
        episodeId = destination.episodeId.toTraktId(),
        origin = origin,
        onMessage = ::showSnackMessage,
        requestReview = ::requestReviewIfNeeded,
    )
    private val ratings = ratingsFactory.create(
        scope = viewModelScope,
        showId = destination.showId.toTraktId(),
        episodeId = destination.episodeId.toTraktId(),
        onMessage = ::showSnackMessage,
        currentEpisode = { episodeDetailsState.value },
    )

    init {
        ratings.load()
        observeData()
        observeProgress()

        loadData(
            showId = destination.showId.toTraktId(),
            episodeId = destination.episodeId.toTraktId(),
            seasonEpisode = SeasonEpisode(
                season = destination.season,
                episode = destination.episode,
            ),
        )
    }

    private fun loadData(
        showId: TraktId,
        episodeId: TraktId,
        seasonEpisode: SeasonEpisode,
    ) {
        viewModelScope.launch {
            try {
                val user = sessionManager.getProfile()

                val (show, episode) = coroutineScope {
                    val showAsync = async { getShowDetailsUseCase.getShowDetails(showId) }
                    val episodeAsync = async {
                        getEpisodeDetailsUseCase.getEpisodeDetails(
                            showId = showId,
                            episodeId = episodeId,
                            seasonEpisode = seasonEpisode,
                        )
                    }
                    return@coroutineScope Pair(
                        showAsync.await(),
                        episodeAsync.await(),
                    )
                }

                if (show != null && episode != null) {
                    userState.update { user }
                    showDetailsState.update { show }
                    episodeDetailsState.update { episode }

                    loadTranslations(showId, episodeId, seasonEpisode)

                    viewModelScope.launch {
                        val historyAsync = async { history.load(episode.ids.trakt) }
                        val streamingsAsync = async { loadStreamings(show.ids, episode, user) }
                        awaitAll(historyAsync, streamingsAsync)
                    }

                    loadExternalRatings(showId, episode.seasonEpisode)
                    loadCastCrew(showId, episode.seasonEpisode)
                    loadSeason(showId, episode.seasonEpisode)
                    loadComments(showId, episode.seasonEpisode)
                    loadRelatedShows(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading details: %s", error.message)
                }
            }
        }
    }

    private fun observeData() {
        dataChanges.observe(Kind.History, exclude = origin)
            .debounce(300.milliseconds)
            .onEach {
                val show = showDetailsState.value ?: return@onEach
                val episode = episodeDetailsState.value ?: return@onEach
                val user = userState.value ?: return@onEach

                viewModelScope.launch {
                    val historyAsync = async { history.load(episode.ids.trakt) }
                    val streamingsAsync = async { loadStreamings(show.ids, episode, user) }
                    awaitAll(historyAsync, streamingsAsync)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeProgress() {
        dataChanges.observe(Kind.Progress)
            .debounce(300.milliseconds)
            .onEach {
                ratings.loadWatched()
                loadSeason(
                    showId = destination.showId.toTraktId(),
                    seasonEpisode = SeasonEpisode(
                        season = destination.season,
                        episode = destination.episode,
                    ),
                )
            }
            .launchIn(viewModelScope)
    }

    private fun loadTranslations(
        showId: TraktId,
        episodeId: TraktId,
        seasonEpisode: SeasonEpisode,
    ) {
        viewModelScope.launch {
            try {
                episodeTranslationState.value = getLocalizedTitlesUseCase.getEpisodeTranslation(
                    episodeId = episodeId,
                    showId = showId,
                    seasonEpisode = seasonEpisode,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading translations")
                }
            }
        }
    }

    private fun loadExternalRatings(
        showId: TraktId,
        seasonEpisode: SeasonEpisode,
    ) {
        viewModelScope.launch {
            try {
                val ratings = getExternalRatingsUseCase.getExternalRatings(
                    showId = showId,
                    seasonEpisode = seasonEpisode,
                )
                episodeRatingsState.update { ratings }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading external ratings: %s", error.message)
                }
            }
        }
    }

    private suspend fun loadStreamings(
        showIds: Ids,
        episode: Episode,
        user: User?,
    ) {
        try {
            if (!sessionManager.isAuthenticated() || user == null) {
                return
            }
            episodeStreamingsState.update { it.copy(loading = true) }

            val plexService = getPlexUseCase.getPlexStatus(
                showId = showIds.trakt,
                episodeId = episode.ids.trakt,
            )
            if (plexService.isPlex) {
                val plexStream = plexService.plexSlug
                    ?.let {
                        getPlexUseCase.getPlexStreamUrl(
                            episodeTraktId = episode.ids.trakt,
                            showTraktId = showIds.trakt,
                        )
                    }

                episodeStreamingsState.update {
                    it.copy(
                        plex = true,
                        plexStream = plexStream,
                        slug = plexService.plexSlug,
                        loading = false,
                        info = null,
                    )
                }
                return
            }

            val streamingService = getStreamingsUseCase.getStreamingService(
                user = user,
                request = StreamingsRequest(
                    mediaType = MediaType.Episode,
                    mediaId = showIds.trakt,
                    seasonEpisode = episode.seasonEpisode,
                ),
            )

            episodeStreamingsState.update {
                it.copy(
                    slug = showIds.plex,
                    loading = false,
                    service = streamingService.streamingService,
                    noServices = streamingService.noServices,
                    info = null,
                )
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                showSnackMessage(StaticStringResource(error.toString()))
                Timber.e("Error loading streaming services: %s", error.message)
                episodeStreamingsState.update { StreamingsState() }
            }
        }
    }

    private fun loadCastCrew(
        showId: TraktId,
        seasonEpisode: SeasonEpisode,
    ) {
        viewModelScope.launch {
            try {
                val showCast = getCastCrewUseCase.getCastCrew(showId, seasonEpisode)
                episodeCastState.update { showCast }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading cast and crew: %s", error.message)
                }
            }
        }
    }

    private fun loadSeason(
        showId: TraktId,
        seasonEpisode: SeasonEpisode,
    ) {
        viewModelScope.launch {
            try {
                val episodes = getSeasonUseCase.getEpisodeSeason(showId, seasonEpisode)
                val progress = when (loadUserProgressUseCase.isShowsLoaded()) {
                    true -> loadUserProgressUseCase.loadLocalShows()
                    false -> loadUserProgressUseCase.loadShowsProgress(notifyUpdate = false)
                }.firstOrNull {
                    it.showId == showId
                }

                episodeSeasonState.update {
                    episodes.map { episode ->
                        val episodeProgress = progress?.seasons
                            ?.firstOrNull { it.number == episode.season }
                            ?.episodes
                            ?.firstOrNull { it.id == episode.ids.trakt }

                        episode to episodeProgress?.lastWatchedAt
                    }.toImmutableList()
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading season: %s", error.message)
                }
            }
        }
    }

    private fun loadComments(
        showId: TraktId,
        seasonEpisode: SeasonEpisode,
    ) {
        viewModelScope.launch {
            try {
                val comments = getCommentsUseCase.getComments(showId, seasonEpisode)
                episodeCommentsState.update { comments }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e(error, "Error loading comments: %s", error.message)
                }
            }
        }
    }

    private fun loadRelatedShows(showId: TraktId) {
        viewModelScope.launch {
            try {
                val relatedShows = getRelatedShowsUseCase.getRelatedShows(showId)
                episodeRelatedState.update { relatedShows }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading related shows: %s", error.message)
                }
            }
        }
    }

    fun addToHistory(customDate: DateSelectionResult? = null) = history.addToHistory(customDate)

    fun removeFromHistory(episodePlayId: Long) = history.removeFromHistory(episodePlayId)

    fun removeAllFromHistory() = history.removeAllFromHistory()

    fun changeRating(rating: Int?) = ratings.changeRating(rating)

    fun dropEpisodePlayback() {
        viewModelScope.launch {
            try {
                val showIds = showDetailsState.value?.ids ?: return@launch
                val episode = episodeDetailsState.value ?: return@launch
                val user = userState.value ?: return@launch

                episodeStreamingsState.update { it.copy(loading = true) }
                dropPlaybackUseCase.dropEpisodePlayback(
                    showId = showIds.trakt,
                    episodeId = episode.ids.trakt,
                )

                loadStreamings(
                    showIds = showIds,
                    episode = episode,
                    user = user,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    episodeStreamingsState.update { it.copy(loading = false) }
                    Timber.e("Error dropping playback: %s", error.message)
                }
            }
        }
    }

    private suspend fun requestReviewIfNeeded() {
        appReviewUseCase.incrementCount()
        reviewState.update {
            appReviewUseCase.shouldRequest()
        }
    }

    private fun showSnackMessage(message: StringResource) {
        snackMessageState.update { message }
    }

    fun clearWatchNowTip() {
        viewModelScope.launch {
            tutorialsManager.acknowledge(TutorialKey.WatchNowMore)
            episodeStreamingsState.update { it.copy(info = null) }
        }
    }

    fun clearInfoMessage() {
        snackMessageState.update { null }
    }

    fun clearReviewRequest() {
        reviewState.update { false }
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        userState,
        showDetailsState,
        episodeDetailsState,
        episodeRatingsState,
        episodeStreamingsState,
        episodeCastState,
        episodeRelatedState,
        episodeCommentsState,
        episodeSeasonState,
        history.history,
        episodeTranslationState,
        loadingState,
        snackMessageState,
        reviewState,
        ratings.userRating,
    ) { states ->
        EpisodeDetailsState(
            user = states[0] as User?,
            showDetails = states[1] as Show?,
            episodeDetails = states[2] as Episode?,
            episodeRatings = states[3] as ExternalRating?,
            episodeStreamings = states[4] as StreamingsState,
            episodeCast = states[5] as ImmutableList<CastPerson>?,
            episodeRelated = states[6] as ImmutableList<Show>?,
            episodeComments = states[7] as ImmutableList<Comment>?,
            episodeSeason = states[8] as ImmutableList<Pair<Episode, Instant?>>?,
            episodeHistory = states[9] as HistoryState,
            episodeTranslation = states[10] as MediaTranslation?,
            isLoading = states[11] as Boolean,
            snackMessage = states[12] as StringResource?,
            isReviewRequest = states[13] as Boolean,
            userRating = states[14] as UserRatingState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
