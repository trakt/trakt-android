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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.details.ratings.UserRatingState
import tv.trakt.trakt.app.core.details.ratings.usecases.ChangeFavoriteUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.ChangeRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.GetUserRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.IsFavoriteUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.IsWatchedUseCase
import tv.trakt.trakt.app.core.details.show.ShowDetailsState.CollectionState
import tv.trakt.trakt.app.core.details.show.ShowDetailsState.StreamingsState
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
import tv.trakt.trakt.app.core.details.show.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.app.core.details.show.usecases.collection.ChangeWatchlistUseCase
import tv.trakt.trakt.app.core.details.show.usecases.collection.GetCollectionUseCase
import tv.trakt.trakt.app.core.details.show.usecases.streamings.GetPlexUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.lists.usecases.ListItemLimitException
import tv.trakt.trakt.common.core.lists.usecases.toStringResource
import tv.trakt.trakt.common.core.streamings.model.StreamingsRequest
import tv.trakt.trakt.common.core.streamings.usecase.GetPriorityStreamingUseCase
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.core.tutorials.TutorialsManager
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.helpers.DynamicStringResource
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
import tv.trakt.trakt.resources.R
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
    private val getCollectionUseCase: GetCollectionUseCase,
    private val historyUseCase: ChangeHistoryUseCase,
    private val watchlistUseCase: ChangeWatchlistUseCase,
    private val getUserRatingUseCase: GetUserRatingUseCase,
    private val changeRatingUseCase: ChangeRatingUseCase,
    private val isWatchedUseCase: IsWatchedUseCase,
    private val isFavoriteUseCase: IsFavoriteUseCase,
    private val changeFavoriteUseCase: ChangeFavoriteUseCase,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val loadUserWatchlistUseCase: LoadUserWatchlistUseCase,
    private val dataChanges: DataChanges,
    private val sessionManager: SessionManager,
    private val tutorialsManager: TutorialsManager,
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
    private val showCollectionState = MutableStateFlow(initialState.showCollection)
    private val showTranslationState = MutableStateFlow(initialState.showTranslation)
    private val userRatingState = MutableStateFlow(initialState.userRating)
    private val userState = MutableStateFlow(initialState.user)
    private val snackMessageState = MutableStateFlow(initialState.snackMessage)

    private var userDataLoaded = false

    private val show = savedStateHandle.toRoute<ShowDestination>()
    private var loadingJob: Job? = null

    init {
        loadUserData()
        loadData(show.showId.toTraktId())
        observeProgress()
    }

    private fun observeProgress() {
        dataChanges.observe(Kind.Progress)
            .debounce(300.milliseconds)
            .onEach {
                loadSeasons(show.showId.toTraktId())
                loadWatched()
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

                    loadCollection(showId)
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

    private fun loadUserData() {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val mediaId = show.showId.toTraktId()
                coroutineScope {
                    val ratingAsync = async { getUserRatingUseCase.getRating(mediaId, MediaType.Show) }
                    val watchedAsync = async { isWatchedUseCase.isShowWatched(mediaId) }
                    val favoriteAsync = async { isFavoriteUseCase.isShowFavorite(mediaId) }
                    val rating = ratingAsync.await()
                    val watched = watchedAsync.await()
                    val favorite = favoriteAsync.await()
                    userRatingState.update {
                        it.copy(rating = rating, watched = watched, favorite = favorite)
                    }
                }
                userDataLoaded = true
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading user rating data")
                }
            }
        }
    }

    private fun loadWatched() {
        viewModelScope.launch {
            if (!userDataLoaded || !sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val watched = isWatchedUseCase.isShowWatched(show.showId.toTraktId())
                userRatingState.update { it.copy(watched = watched) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading watched status")
                }
            }
        }
    }

    private fun loadCollection(showId: TraktId) {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                showCollectionState.update {
                    it.copy(
                        isWatchedLoading = true,
                        isWatchlistLoading = true,
                    )
                }

                coroutineScope {
                    val show = checkNotNull(showDetailsState.value) {
                        "Show details must be loaded before loading collection"
                    }

                    val watchedAsync = async { getCollectionUseCase.getWatchedShow(show) }
                    val watchlistAsync = async { getCollectionUseCase.getWatchlistShow(showId) }

                    val watched = watchedAsync.await()
                    showCollectionState.update {
                        it.copy(
                            isWatchedLoading = false,
                            isWatched = watched != null,
                            episodesPlays = watched?.episodesPlays ?: 0,
                            episodesPlaysWithoutSpecials = watched?.episodesPlaysWithoutSpecials ?: 0,
                            episodesAiredCount = watched?.episodesAired ?: 0,
                        )
                    }

                    val watchlist = watchlistAsync.await()
                    showCollectionState.update {
                        it.copy(
                            isWatchlistLoading = false,
                            isWatchlist = watchlist != null,
                        )
                    }
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading collection: %s", error.message)
                    showCollectionState.update { CollectionState() }
                }
            }
        }
    }

    fun toggleHistory(customDate: DateSelectionResult? = null) {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated() || showCollectionState.value.isWatchedLoading) {
                return@launch
            }
            try {
                showCollectionState.update { it.copy(isWatchedLoading = true) }

                val watched = historyUseCase.addToHistory(
                    showId = show.showId.toTraktId(),
                    episodesPlays = showCollectionState.value.episodesPlays,
                    episodesPlaysWithoutSpecials = showCollectionState.value.episodesPlaysWithoutSpecials,
                    episodesAiredCount = showCollectionState.value.episodesAiredCount,
                    customDate = customDate,
                )

                loadUserProgressUseCase.loadShowsProgress()
                dataChanges.notify(Kind.History, Kind.Progress)

                showCollectionState.update {
                    it.copy(
                        isWatchlist = false,
                        isWatched = true,
                        isWatchedLoading = false,
                        episodesPlays = watched.episodesPlays,
                        episodesPlaysWithoutSpecials = watched.episodesPlaysWithoutSpecials,
                        episodesAiredCount = it.episodesAiredCount,
                    )
                }

                showSnackMessage(DynamicStringResource(R.string.text_info_history_added))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error toggling history: %s", error.message)
                }
            }
        }
    }

    fun removeAllFromHistory() {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated() || showCollectionState.value.isWatchedLoading) {
                return@launch
            }
            try {
                showCollectionState.update { it.copy(isWatchedLoading = true) }

                historyUseCase.removeFromHistory(show.showId.toTraktId())

                loadUserProgressUseCase.loadShowsProgress()
                dataChanges.notify(Kind.History, Kind.Progress)

                showCollectionState.update {
                    it.copy(
                        isWatched = false,
                        isWatchedLoading = false,
                        episodesPlays = 0,
                    )
                }

                showSnackMessage(DynamicStringResource(R.string.text_info_history_removed))
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error removing show history: %s", error.message)
                }
            }
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            val details = showDetailsState.value ?: return@launch
            if (!sessionManager.isAuthenticated() || userRatingState.value.favoriteLoading) {
                return@launch
            }
            val favorite = !userRatingState.value.favorite
            try {
                userRatingState.update { it.copy(favorite = favorite, favoriteLoading = true) }
                changeFavoriteUseCase.changeShowFavorite(details, favorite)
                userRatingState.update { it.copy(favoriteLoading = false) }
                showSnackMessage(
                    DynamicStringResource(
                        if (favorite) R.string.text_info_favorites_added else R.string.text_info_favorites_removed,
                    ),
                )
            } catch (error: ListItemLimitException) {
                userRatingState.update { it.copy(favorite = !favorite, favoriteLoading = false) }
                showSnackMessage(error.toStringResource())
            } catch (error: Exception) {
                error.rethrowCancellation {
                    userRatingState.update { it.copy(favorite = !favorite, favoriteLoading = false) }
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e(error, "Error changing favorite")
                }
            }
        }
    }

    fun changeRating(rating: Int?) {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated() || userRatingState.value.loading) {
                return@launch
            }
            val previousRating = userRatingState.value.rating
            try {
                userRatingState.update { it.copy(rating = rating, loading = true) }
                changeRatingUseCase.changeRating(
                    mediaId = show.showId.toTraktId(),
                    mediaType = MediaType.Show,
                    rating = rating,
                )
                userRatingState.update { it.copy(loading = false) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    userRatingState.update { it.copy(rating = previousRating, loading = false) }
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e(error, "Error changing rating")
                }
            }
        }
    }

    fun toggleWatchlist() {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            try {
                showCollectionState.update { it.copy(isWatchlistLoading = true) }

                if (showCollectionState.value.isWatchlist) {
                    watchlistUseCase.removeFromWatchlist(show.showId.toTraktId())
                    showCollectionState.update {
                        it.copy(isWatchlist = false, isWatchlistLoading = false)
                    }
                    showSnackMessage(DynamicStringResource(R.string.text_info_watchlist_removed))
                } else {
                    watchlistUseCase.addToWatchlist(show.showId.toTraktId())
                    showCollectionState.update {
                        it.copy(isWatchlist = true, isWatchlistLoading = false)
                    }
                    showSnackMessage(DynamicStringResource(R.string.text_info_watchlist_added))
                }

                loadUserWatchlistUseCase.loadWatchlist()
                dataChanges.notify(Kind.Watchlist)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error toggling watchlist: %s", error.message)
                }
            }
        }
    }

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
    val state: StateFlow<ShowDetailsState> = combine(
        loadingState,
        showDetailsState,
        showRatingsState,
        showVideosState,
        showCastState,
        showRelatedState,
        showCommentsState,
        showListsState,
        showStreamingsState,
        showCollectionState,
        showSeasonsState,
        userState,
        snackMessageState,
        showTranslationState,
        userRatingState,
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
