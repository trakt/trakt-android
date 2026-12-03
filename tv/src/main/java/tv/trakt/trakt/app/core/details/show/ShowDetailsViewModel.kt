@file:OptIn(FlowPreview::class)

package tv.trakt.trakt.app.core.details.show

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
import tv.trakt.trakt.app.core.details.ratings.UserRatingState
import tv.trakt.trakt.app.core.details.show.ShowDetailsState.CollectionState
import tv.trakt.trakt.app.core.details.show.ShowDetailsState.StreamingsState
import tv.trakt.trakt.app.core.details.show.delegates.ShowCollectionDelegate
import tv.trakt.trakt.app.core.details.show.delegates.ShowUserRatingDelegate
import tv.trakt.trakt.app.core.details.show.models.ShowSeasons
import tv.trakt.trakt.app.core.details.show.navigation.ShowDestination
import tv.trakt.trakt.app.core.details.show.usecases.GetCastCrewUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetCommentsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetCustomListsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetExternalRatingsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetExtraVideosUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetRelatedShowsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetShowDetailsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.GetShowSeasonsUseCase
import tv.trakt.trakt.app.core.details.show.usecases.streamings.GetPlexUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.streamings.model.StreamingsRequest
import tv.trakt.trakt.common.core.streamings.usecase.GetPriorityStreamingUseCase
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.core.tutorials.TutorialsManager
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey
import tv.trakt.trakt.common.helpers.StaticStringResource
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.CastPerson
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.ExtraVideo
import tv.trakt.trakt.common.model.Ids
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.toTraktId
import kotlin.time.Duration.Companion.milliseconds

internal class ShowDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val getDetailsUseCase: GetShowDetailsUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val getExternalRatingsUseCase: GetExternalRatingsUseCase,
    private val getExtraVideosUseCase: GetExtraVideosUseCase,
    private val getCastCrewUseCase: GetCastCrewUseCase,
    private val getRelatedShowsUseCase: GetRelatedShowsUseCase,
    private val getCommentsUseCase: GetCommentsUseCase,
    private val getStreamingsUseCase: GetPriorityStreamingUseCase,
    private val getPlexUseCase: GetPlexUseCase,
    private val getListsUseCase: GetCustomListsUseCase,
    private val getSeasonsUseCase: GetShowSeasonsUseCase,
    private val dataChanges: DataChanges,
    private val sessionManager: SessionManager,
    private val tutorialsManager: TutorialsManager,
    collectionFactory: ShowCollectionDelegate.Factory,
    ratingsFactory: ShowUserRatingDelegate.Factory,
) : ViewModel() {
    private val initialState = ShowDetailsState()

    private val loadingState = MutableStateFlow(initialState.isLoading)
    private val showDetailsState = MutableStateFlow(initialState.showDetails)
    private val showRatingsState = MutableStateFlow(initialState.showRatings)
    private val showVideosState = MutableStateFlow(initialState.showVideos)
    private val showCastState = MutableStateFlow(initialState.showCast)
    private val showRelatedState = MutableStateFlow(initialState.showRelated)
    private val showCommentsState = MutableStateFlow(initialState.showComments)
    private val showListsState = MutableStateFlow(initialState.showLists)
    private val showStreamingsState = MutableStateFlow(initialState.showStreamings)
    private val showSeasonsState = MutableStateFlow(initialState.showSeasons)
    private val showTranslationState = MutableStateFlow(initialState.showTranslation)
    private val userState = MutableStateFlow(initialState.user)
    private val snackMessageState = MutableStateFlow(initialState.snackMessage)

    private val show = savedStateHandle.toRoute<ShowDestination>()
    private var loadingJob: Job? = null

    private val collection = collectionFactory.create(
        scope = viewModelScope,
        showId = show.showId.toTraktId(),
        onMessage = ::showSnackMessage,
        currentShow = { showDetailsState.value },
    )
    private val ratings = ratingsFactory.create(
        scope = viewModelScope,
        showId = show.showId.toTraktId(),
        onMessage = ::showSnackMessage,
        currentShow = { showDetailsState.value },
    )

    init {
        ratings.load()
        loadData(show.showId.toTraktId())
        observeProgress()
    }

    private fun observeProgress() {
        dataChanges.observe(Kind.Progress)
            .debounce(300.milliseconds)
            .onEach {
                loadSeasons(show.showId.toTraktId())
                ratings.loadWatched()
            }
            .launchIn(viewModelScope)
    }

    private fun loadData(showId: TraktId) {
        viewModelScope.launch {
            try {
                val user = sessionManager.getProfile()
                val show = getDetailsUseCase.getShowDetails(showId)
                show?.let {
                    userState.update { user }
                    showDetailsState.update { show }

                    collection.load()
                    loadTranslations(showId)
                    loadStreamings(it.ids, user)

                    loadExternalRatings(showId)
                    loadExtraVideos(showId)
                    loadCastCrew(showId)
                    loadSeasons(showId)
                    loadComments(showId)
                    loadRelatedShows(showId)
                    loadLists(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading show details: %s", error.message)
                }
            }
        }
    }

    private fun loadTranslations(showId: TraktId) {
        viewModelScope.launch {
            try {
                showTranslationState.update {
                    getLocalizedTitlesUseCase.getShowTranslation(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e("Error loading translations: %s", error.message)
                }
            }
        }
    }

    private fun loadExternalRatings(showId: TraktId) {
        viewModelScope.launch {
            try {
                showRatingsState.update {
                    getExternalRatingsUseCase.getExternalRatings(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading external ratings: %s", error.message)
                }
            }
        }
    }

    private fun loadExtraVideos(showId: TraktId) {
        viewModelScope.launch {
            try {
                showVideosState.update {
                    getExtraVideosUseCase.getExtraVideos(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading extra videos: %s", error.message)
                }
            }
        }
    }

    private fun loadCastCrew(showId: TraktId) {
        viewModelScope.launch {
            try {
                showCastState.update {
                    getCastCrewUseCase.getCastCrew(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading cast and crew: %s", error.message)
                }
            }
        }
    }

    private fun loadSeasons(showId: TraktId) {
        viewModelScope.launch {
            if (showSeasonsState.value.isSeasonLoading) {
                return@launch
            }
            try {
                showSeasonsState.update {
                    getSeasonsUseCase.getAllSeasons(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading seasons: %s", error.message)
                }
            }
        }
    }

    fun loadSeason(season: ShowSeasons.SeasonItem) {
        loadingJob = viewModelScope.launch {
            delay(250.milliseconds)
            showSeasonsState.update {
                it.copy(isSeasonLoading = true)
            }
        }

        viewModelScope.launch {
            if (showSeasonsState.value.isSeasonLoading ||
                season.season.number == showSeasonsState.value.selectedSeason?.season?.number
            ) {
                loadingJob?.cancel()
                return@launch
            }

            try {
                showSeasonsState.update {
                    it.copy(selectedSeason = season)
                }

                val episodes = getSeasonsUseCase.getSeason(
                    showId = show.showId.toTraktId(),
                    season = season.season.number,
                )

                showSeasonsState.update {
                    it.copy(
                        selectedSeason = season,
                        selectedSeasonEpisodes = episodes,
                        isSeasonLoading = false,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading season: %s", error.message)
                    showSeasonsState.update { it.copy(isSeasonLoading = false) }
                }
            } finally {
                loadingJob?.cancel()
            }
        }
    }

    private fun loadRelatedShows(showId: TraktId) {
        viewModelScope.launch {
            try {
                showRelatedState.update {
                    getRelatedShowsUseCase.getRelatedShows(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading related shows: %s", error.message)
                }
            }
        }
    }

    private fun loadComments(showId: TraktId) {
        viewModelScope.launch {
            try {
                showCommentsState.update {
                    getCommentsUseCase.getComments(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading comments: %s", error.message)
                }
            }
        }
    }

    private fun loadLists(showId: TraktId) {
        viewModelScope.launch {
            try {
                coroutineScope {
                    val officialListsAsync = async { getListsUseCase.getOfficialLists(showId) }
                    val personalListsAsync = async { getListsUseCase.getPersonalLists(showId) }

                    showListsState.update {
                        (officialListsAsync.await() + personalListsAsync.await())
                            .toImmutableList()
                    }
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e(error, "Error loading lists: %s", error.message)
                }
            }
        }
    }

    private fun loadStreamings(
        showIds: Ids,
        user: User?,
    ) {
        viewModelScope.launch {
            try {
                if (!sessionManager.isAuthenticated() || user == null) {
                    return@launch
                }
                showStreamingsState.update { it.copy(loading = true) }

                val plexService = getPlexUseCase.getPlexStatus(showIds.trakt)
                if (plexService.isPlex) {
                    showStreamingsState.update {
                        it.copy(
                            plex = true,
                            slug = plexService.plexSlug,
                            loading = false,
                            info = null,
                        )
                    }
                    return@launch
                }

                val streamingService = getStreamingsUseCase.getStreamingService(
                    user = user,
                    request = StreamingsRequest(
                        mediaType = MediaType.Show,
                        mediaId = showIds.trakt,
                    ),
                )

                showStreamingsState.update {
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
                    showStreamingsState.update { StreamingsState() }
                    Timber.e("Error loading streaming services: %s", error.message)
                }
            }
        }
    }

    fun toggleHistory(customDate: DateSelectionResult? = null) = collection.toggleHistory(customDate)

    fun removeAllFromHistory() = collection.removeAllFromHistory()

    fun toggleWatchlist() = collection.toggleWatchlist()

    fun toggleFavorite() = ratings.toggleFavorite()

    fun changeRating(rating: Int?) = ratings.changeRating(rating)

    private fun showSnackMessage(message: StringResource) {
        snackMessageState.update { message }
    }

    fun clearWatchNowTip() {
        viewModelScope.launch {
            tutorialsManager.acknowledge(TutorialKey.WatchNowMore)
            showStreamingsState.update { it.copy(info = null) }
        }
    }

    fun clearInfoMessage() {
        snackMessageState.update { null }
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        loadingState,
        showDetailsState,
        showRatingsState,
        showVideosState,
        showCastState,
        showRelatedState,
        showCommentsState,
        showListsState,
        showStreamingsState,
        collection.collection,
        showSeasonsState,
        userState,
        snackMessageState,
        showTranslationState,
        ratings.userRating,
    ) { states ->
        ShowDetailsState(
            isLoading = states[0] as Boolean,
            showDetails = states[1] as Show?,
            showRatings = states[2] as ExternalRating?,
            showVideos = states[3] as ImmutableList<ExtraVideo>?,
            showCast = states[4] as ImmutableList<CastPerson>?,
            showRelated = states[5] as ImmutableList<Show>?,
            showComments = states[6] as ImmutableList<Comment>?,
            showLists = states[7] as ImmutableList<CustomList>?,
            showStreamings = states[8] as StreamingsState,
            showCollection = states[9] as CollectionState,
            showSeasons = states[10] as ShowSeasons,
            user = states[11] as User?,
            snackMessage = states[12] as StringResource?,
            showTranslation = states[13] as MediaTranslation?,
            userRating = states[14] as UserRatingState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
