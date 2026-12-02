package tv.trakt.trakt.app.core.details.movie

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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.details.movie.MovieDetailsState.CollectionState
import tv.trakt.trakt.app.core.details.movie.MovieDetailsState.StreamingsState
import tv.trakt.trakt.app.core.details.movie.navigation.MovieDestination
import tv.trakt.trakt.app.core.details.movie.usecases.GetCastCrewUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetCommentsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetCustomListsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetExternalRatingsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetExtraVideosUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetMovieDetailsUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.GetRelatedMoviesUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.ChangeWatchlistUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.collection.GetCollectionUseCase
import tv.trakt.trakt.app.core.details.movie.usecases.streamings.GetPlexUseCase
import tv.trakt.trakt.app.core.details.ratings.UserRatingState
import tv.trakt.trakt.app.core.details.ratings.usecases.ChangeFavoriteUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.ChangeRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.GetUserRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.IsFavoriteUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.IsWatchedUseCase
import tv.trakt.trakt.app.core.plex.usecase.DropPlaybackUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.lists.usecases.ListItemLimitException
import tv.trakt.trakt.common.core.lists.usecases.toStringResource
import tv.trakt.trakt.common.core.streamings.model.StreamingsRequest
import tv.trakt.trakt.common.core.streamings.usecase.GetPriorityStreamingUseCase
import tv.trakt.trakt.common.core.streamings.usecase.GetYouTubeSpecialUseCase
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.core.tutorials.TutorialsManager
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserWatchlistUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.firebase.inappreview.RequestAppReviewUseCase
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
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.streamings.YouTubeSpecial
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.resources.R
import kotlin.time.Duration.Companion.milliseconds

internal class MovieDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val getDetailsUseCase: GetMovieDetailsUseCase,
    private val getExternalRatingsUseCase: GetExternalRatingsUseCase,
    private val getExtraVideosUseCase: GetExtraVideosUseCase,
    private val getCastCrewUseCase: GetCastCrewUseCase,
    private val getRelatedMoviesUseCase: GetRelatedMoviesUseCase,
    private val getCommentsUseCase: GetCommentsUseCase,
    private val getListsUseCase: GetCustomListsUseCase,
    private val getStreamingsUseCase: GetPriorityStreamingUseCase,
    private val getPlexUseCase: GetPlexUseCase,
    private val getYouTubeSpecialUseCase: GetYouTubeSpecialUseCase,
    private val dropPlaybackUseCase: DropPlaybackUseCase,
    private val getCollectionUseCase: GetCollectionUseCase,
    private val watchlistUseCase: ChangeWatchlistUseCase,
    private val historyUseCase: ChangeHistoryUseCase,
    private val getUserRatingUseCase: GetUserRatingUseCase,
    private val changeRatingUseCase: ChangeRatingUseCase,
    private val isWatchedUseCase: IsWatchedUseCase,
    private val isFavoriteUseCase: IsFavoriteUseCase,
    private val changeFavoriteUseCase: ChangeFavoriteUseCase,
    private val appReviewUseCase: RequestAppReviewUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val dataChanges: DataChanges,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val loadUserWatchlistUseCase: LoadUserWatchlistUseCase,
    private val sessionManager: SessionManager,
    private val tutorialsManager: TutorialsManager,
) : ViewModel() {
    private val initialState = MovieDetailsState()
    private val origin = ChangeOrigin.unique()

    private val movieDetailsState = MutableStateFlow(initialState.movieDetails)
    private val movieRatingsState = MutableStateFlow(initialState.movieRatings)
    private val movieVideosState = MutableStateFlow(initialState.movieVideos)
    private val movieCastState = MutableStateFlow(initialState.movieCast)
    private val movieRelatedState = MutableStateFlow(initialState.movieRelated)
    private val movieCommentsState = MutableStateFlow(initialState.movieComments)
    private val movieListsState = MutableStateFlow(initialState.movieLists)
    private val movieStreamingsState = MutableStateFlow(initialState.movieStreamings)
    private val movieCollectionState = MutableStateFlow(initialState.movieCollection)
    private val movieTranslationState = MutableStateFlow(initialState.movieTranslation)
    private val userRatingState = MutableStateFlow(initialState.userRating)
    private val userState = MutableStateFlow(initialState.user)
    private val loadingState = MutableStateFlow(initialState.isLoading)
    private val reviewState = MutableStateFlow(initialState.isReviewRequest)
    private val snackMessageState = MutableStateFlow(initialState.snackMessage)

    private var userDataLoaded = false

    private val movie = savedStateHandle.toRoute<MovieDestination>()

    init {
        loadUserData()
        loadData(TraktId(movie.movieId))
        observeData()
    }

    private fun loadData(movieId: TraktId) {
        viewModelScope.launch {
            try {
                val user = sessionManager.getProfile()
                val movie = getDetailsUseCase.getMovieDetails(movieId)
                movie?.let {
                    userState.update { user }
                    movieDetailsState.update { movie }

                    loadTranslations(movieId)

                    viewModelScope.launch {
                        val collectionAsync = async { loadCollection(movieId, force = false) }
                        val streamingsAsync = async { loadStreamings(it.ids, user) }
                        awaitAll(collectionAsync, streamingsAsync)
                    }

                    loadExternalRatings(movieId)
                    loadExtraVideos(movieId)
                    loadCastCrew(movieId)
                    loadComments(movieId)
                    loadRelatedMovies(movieId)
                    loadLists(movieId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    showSnackMessage(StaticStringResource(error.toString()))
                    Timber.e("Error loading movie details: %s", error.message)
                }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeData() {
        dataChanges.observe(Kind.Progress)
            .debounce(250.milliseconds)
            .onEach { loadWatched() }
            .launchIn(viewModelScope)

        dataChanges.observe(Kind.History, exclude = origin)
            .debounce(250.milliseconds)
            .onEach {
                val movie = movieDetailsState.value ?: return@onEach
                val user = userState.value ?: return@onEach
                viewModelScope.launch {
                    val collectionAsync = async { loadCollection(movie.ids.trakt, force = true) }
                    val streamingsAsync = async { loadStreamings(movieIds = movie.ids, user = user) }
                    awaitAll(collectionAsync, streamingsAsync)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadTranslations(movieId: TraktId) {
        viewModelScope.launch {
            try {
                movieTranslationState.value = getLocalizedTitlesUseCase.getMovieTranslation(movieId)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading translations")
                }
            }
        }
    }

    private fun loadExternalRatings(movieId: TraktId) {
        viewModelScope.launch {
            try {
                val movieRatings = getExternalRatingsUseCase.getExternalRatings(movieId)
                movieRatingsState.value = movieRatings
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e("Error loading external ratings: %s", e.message)
                }
            }
        }
    }

    private fun loadExtraVideos(movieId: TraktId) {
        viewModelScope.launch {
            try {
                val movieVideos = getExtraVideosUseCase.getExtraVideos(movieId)
                movieVideosState.value = movieVideos
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e("Error loading extra videos: %s", e.message)
                }
            }
        }
    }

    private fun loadCastCrew(movieId: TraktId) {
        viewModelScope.launch {
            try {
                val movieCast = getCastCrewUseCase.getCastCrew(movieId)
                movieCastState.value = movieCast
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e("Error loading cast and crew: %s", e.message)
                }
            }
        }
    }

    private fun loadRelatedMovies(movieId: TraktId) {
        viewModelScope.launch {
            try {
                val relatedMovies = getRelatedMoviesUseCase.getRelatedMovies(movieId)
                movieRelatedState.value = relatedMovies
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e("Error loading related movies: %s", e.message)
                }
            }
        }
    }

    private fun loadComments(movieId: TraktId) {
        viewModelScope.launch {
            try {
                val movieComments = getCommentsUseCase.getComments(movieId)
                movieCommentsState.value = movieComments
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e("Error loading comments: %s", e.message)
                }
            }
        }
    }

    private fun loadLists(movieId: TraktId) {
        viewModelScope.launch {
            try {
                coroutineScope {
                    val officialListsAsync = async { getListsUseCase.getOfficialLists(movieId) }
                    val personalListsAsync = async { getListsUseCase.getPersonalLists(movieId) }

                    movieListsState.value = (
                        officialListsAsync.await() +
                            personalListsAsync.await()
                    ).toImmutableList()
                }
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e(e, "Error loading lists: %s", e.message)
                }
            }
        }
    }

    private suspend fun loadStreamings(
        movieIds: Ids,
        user: User?,
    ) {
        try {
            if (!sessionManager.isAuthenticated() || user == null) {
                return
            }
            movieStreamingsState.update { it.copy(loading = true) }

            val plexService = getPlexUseCase.getPlexStatus(movieIds.trakt)
            if (plexService.isPlex) {
                val plexStream = plexService.plexSlug
                    ?.let { getPlexUseCase.getPlexStreamUrl(movieIds.trakt) }

                movieStreamingsState.update {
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
                    mediaType = MediaType.Movie,
                    mediaId = movieIds.trakt,
                ),
            )
            val noServices = streamingService.noServices && !hasYouTubeSpecial()

            movieStreamingsState.update {
                it.copy(
                    slug = movieIds.plex,
                    loading = false,
                    service = streamingService.streamingService,
                    noServices = noServices,
                    info = null,
                )
            }
        } catch (e: Exception) {
            e.rethrowCancellation {
                showSnackMessage(StaticStringResource(e.toString()))
                movieStreamingsState.update { StreamingsState() }
                Timber.e("Error loading streaming services: %s", e.message)
            }
        }
    }

    private suspend fun hasYouTubeSpecial(): Boolean {
        val movie = movieDetailsState.value ?: return false
        if (!YouTubeSpecial.isSupported(movie.genres)) {
            return false
        }

        return try {
            getYouTubeSpecialUseCase.getYouTubeSpecial(movie.ids.trakt) != null
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.e(error, "Error loading YouTube special")
            }
            false
        }
    }

    private fun loadUserData() {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val mediaId = movie.movieId.toTraktId()
                coroutineScope {
                    val ratingAsync = async { getUserRatingUseCase.getRating(mediaId, MediaType.Movie) }
                    val watchedAsync = async { isWatchedUseCase.isMovieWatched(mediaId) }
                    val favoriteAsync = async { isFavoriteUseCase.isMovieFavorite(mediaId) }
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
                val watched = isWatchedUseCase.isMovieWatched(movie.movieId.toTraktId())
                userRatingState.update { it.copy(watched = watched) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading watched status")
                }
            }
        }
    }

    private suspend fun loadCollection(
        movieId: TraktId,
        force: Boolean,
    ) {
        if (!sessionManager.isAuthenticated()) {
            return
        }

        try {
            movieCollectionState.update {
                it.copy(
                    isHistoryLoading = true,
                    isWatchlistLoading = true,
                )
            }

            coroutineScope {
                val watchedAsync = async { getCollectionUseCase.getWatchedMovie(movieId, force) }
                val watchlistAsync = async { getCollectionUseCase.getWatchlistMovie(movieId, force) }

                val watched = watchedAsync.await()
                movieCollectionState.update {
                    it.copy(
                        isHistoryLoading = false,
                        isHistory = watched != null,
                        historyCount = watched?.plays ?: 0,
                    )
                }

                val watchlist = watchlistAsync.await()
                movieCollectionState.update {
                    it.copy(
                        isWatchlistLoading = false,
                        isWatchlist = watchlist != null,
                    )
                }
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                showSnackMessage(StaticStringResource(error.toString()))
                movieCollectionState.update { CollectionState() }
                Timber.e("Error loading history: %s", error.message)
            }
        }
    }

    fun addHistory(customDate: DateSelectionResult? = null) {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated() || movieCollectionState.value.isHistoryLoading) {
                return@launch
            }
            try {
                movieCollectionState.update { it.copy(isHistoryLoading = true) }

                historyUseCase.addToHistory(
                    movieId = movie.movieId.toTraktId(),
                    plays = movieCollectionState.value.historyCount,
                    customDate = customDate,
                )
                loadUserProgressUseCase.loadMoviesProgress()
                dataChanges.notify(Kind.History, Kind.Progress, origin = origin)

                movieCollectionState.update {
                    it.copy(
                        isWatchlist = false,
                        isHistory = true,
                        isHistoryLoading = false,
                        historyCount = it.historyCount + 1,
                    )
                }

                requestReviewIfNeeded()
                showSnackMessage(DynamicStringResource(R.string.text_info_history_added))
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e("Error toggling history: %s", e.message)
                }
            }
        }
    }

    fun removeHistory() {
        viewModelScope.launch {
            if (!sessionManager.isAuthenticated() || movieCollectionState.value.isHistoryLoading) {
                return@launch
            }
            try {
                movieCollectionState.update { it.copy(isHistoryLoading = true) }

                historyUseCase.removeFromHistory(movie.movieId.toTraktId())
                loadUserProgressUseCase.loadMoviesProgress()
                dataChanges.notify(Kind.History, Kind.Progress, origin = origin)

                movieCollectionState.update {
                    it.copy(
                        isHistory = false,
                        isHistoryLoading = false,
                        historyCount = 0,
                    )
                }

                showSnackMessage(DynamicStringResource(R.string.text_info_history_removed))
            } catch (e: Exception) {
                e.rethrowCancellation {
                    showSnackMessage(StaticStringResource(e.toString()))
                    Timber.e("Error removing from history: %s", e.message)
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
                movieCollectionState.update { it.copy(isWatchlistLoading = true) }

                if (movieCollectionState.value.isWatchlist) {
                    watchlistUseCase.removeFromWatchlist(movie.movieId.toTraktId())
                    movieCollectionState.update {
                        it.copy(isWatchlist = false, isWatchlistLoading = false)
                    }
                    showSnackMessage(DynamicStringResource(R.string.text_info_watchlist_removed))
                } else {
                    watchlistUseCase.addToWatchlist(movie.movieId.toTraktId())
                    movieCollectionState.update {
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

    fun toggleFavorite() {
        viewModelScope.launch {
            val details = movieDetailsState.value ?: return@launch
            if (!sessionManager.isAuthenticated() || userRatingState.value.favoriteLoading) {
                return@launch
            }
            val favorite = !userRatingState.value.favorite
            try {
                userRatingState.update { it.copy(favorite = favorite, favoriteLoading = true) }
                changeFavoriteUseCase.changeMovieFavorite(details, favorite)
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
                    mediaId = movie.movieId.toTraktId(),
                    mediaType = MediaType.Movie,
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

    fun dropMoviePlayback() {
        viewModelScope.launch {
            try {
                val movieIds = movieDetailsState.value?.ids ?: return@launch
                val user = userState.value ?: return@launch

                movieStreamingsState.update { it.copy(loading = true) }
                dropPlaybackUseCase.dropMoviePlayback(movieIds.trakt)

                loadStreamings(
                    movieIds = movieIds,
                    user = user,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    movieStreamingsState.update { it.copy(loading = false) }
                    Timber.e("Error dropping movie playback: %s", error.message)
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
            movieStreamingsState.update { it.copy(info = null) }
        }
    }

    fun clearInfoMessage() {
        snackMessageState.update { null }
    }

    fun clearReviewRequest() {
        reviewState.update { false }
    }

    val state: StateFlow<MovieDetailsState> = combine(
        loadingState,
        movieDetailsState,
        movieRatingsState,
        movieVideosState,
        movieCastState,
        movieRelatedState,
        movieCommentsState,
        movieListsState,
        movieStreamingsState,
        movieCollectionState,
        movieTranslationState,
        userState,
        snackMessageState,
        reviewState,
        userRatingState,
    ) { states ->
        @Suppress("UNCHECKED_CAST")
        MovieDetailsState(
            isLoading = states[0] as Boolean,
            movieDetails = states[1] as Movie?,
            movieRatings = states[2] as ExternalRating?,
            movieVideos = states[3] as ImmutableList<ExtraVideo>?,
            movieCast = states[4] as ImmutableList<CastPerson>?,
            movieRelated = states[5] as ImmutableList<Movie>?,
            movieComments = states[6] as ImmutableList<Comment>?,
            movieLists = states[7] as ImmutableList<CustomList>?,
            movieStreamings = states[8] as StreamingsState,
            movieCollection = states[9] as CollectionState,
            movieTranslation = states[10] as MediaTranslation?,
            user = states[11] as User?,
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
