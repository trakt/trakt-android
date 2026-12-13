@file:OptIn(FlowPreview::class)

package tv.trakt.trakt.core.summary.movies

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.FlowPreview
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
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.ExtraVideo
import tv.trakt.trakt.common.model.MediaType.Movie
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.summary.helpers.hasLightsaber
import tv.trakt.trakt.core.summary.movies.MovieDetailsState.UserRatingsState
import tv.trakt.trakt.core.summary.movies.delegates.MovieProgressDelegate
import tv.trakt.trakt.core.summary.movies.delegates.MovieUserRatingDelegate
import tv.trakt.trakt.core.summary.movies.features.actors.usecases.GetMovieDirectorUseCase
import tv.trakt.trakt.core.summary.movies.features.socials.GetMovieSocialsUseCase
import tv.trakt.trakt.core.summary.movies.navigation.MovieDetailsDestination
import tv.trakt.trakt.core.summary.movies.usecases.GetMovieDetailsUseCase
import tv.trakt.trakt.core.summary.movies.usecases.GetMovieRatingsUseCase
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity
import kotlin.time.Duration.Companion.milliseconds

internal class MovieDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val getDetailsUseCase: GetMovieDetailsUseCase,
    private val getExternalRatingsUseCase: GetMovieRatingsUseCase,
    private val getMovieDirectorUseCase: GetMovieDirectorUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val getMovieSocialsUseCase: GetMovieSocialsUseCase,
    private val dataChanges: DataChanges,
    private val sessionManager: SessionManager,
    private val analytics: Analytics,
    progressFactory: MovieProgressDelegate.Factory,
    ratingsFactory: MovieUserRatingDelegate.Factory,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<MovieDetailsDestination>()
    private val movieId = destination.movieId.toTraktId()

    private val initialState = MovieDetailsState()
    private val origin = ChangeOrigin.unique()

    private val movieState = MutableStateFlow(initialState.movie)
    private val movieRatingsState = MutableStateFlow(initialState.movieRatings)
    private val movieCreatorState = MutableStateFlow(initialState.movieCreator)
    private val movieTranslationState = MutableStateFlow(initialState.movieTranslation)
    private val movieSocialsState = MutableStateFlow(initialState.movieSocials)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val infoState = MutableStateFlow(initialState.info)
    private val notePromptState = MutableStateFlow(initialState.notePrompt)
    private val watchlistPromptState = MutableStateFlow(initialState.watchlistPrompt)
    private val errorState = MutableStateFlow(initialState.error)
    private val lightsaberState = MutableStateFlow(initialState.lightsaber)

    private val progress = progressFactory.create(
        scope = viewModelScope,
        movieId = movieId,
        origin = origin,
        onInfo = { info -> infoState.update { info } },
        onWatchlistAdded = { watchlistPromptState.update { true } },
        onError = { error -> errorState.update { error } },
    )
    private val ratings = ratingsFactory.create(
        scope = viewModelScope,
        movieId = movieId,
        origin = origin,
        onInfo = { info -> infoState.update { info } },
        onError = { error -> errorState.update { error } },
        onFavoriteAdded = { notePromptState.update { true } },
    )

    init {
        loadData()

        progress.load()
        ratings.load()

        observeHistory()
        observeCheckIn()
        observeLists()
        observeRatings()

        analytics.logScreenView(
            screenName = "movie_details",
        )
    }

    private fun observeCheckIn() {
        dataChanges.observe(Kind.CheckIn, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                progress.load(force = true)
            }
            .launchIn(viewModelScope)
    }

    private fun observeHistory() {
        dataChanges.observe(Kind.History, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                progress.load(force = true)
            }
            .launchIn(viewModelScope)
    }

    private fun observeRatings() {
        dataChanges.observe(Kind.Ratings, exclude = origin)
            .debounce(200.milliseconds)
            .onEach {
                ratings.refresh()
            }
            .launchIn(viewModelScope)
    }

    private fun observeLists() {
        dataChanges.observe(Kind.Lists)
            .debounce(200.milliseconds)
            .onEach {
                progress.refreshLists()
            }
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                var movie = getDetailsUseCase.getLocalMovie(movieId)
                if (movie == null) {
                    loadingState.update { Loading }
                    movie = getDetailsUseCase.getMovie(
                        movieId = movieId,
                    )
                }
                movieState.update { movie }
                lightsaberState.update { hasLightsaber(movie.title) }

                loadTranslations()
                loadRatings(movie)
                loadSocials()
                loadCreator()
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
        viewModelScope.launch {
            try {
                movieTranslationState.update {
                    getLocalizedTitlesUseCase.getMovieTranslation(movieId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadSocials() {
        viewModelScope.launch {
            try {
                movieSocialsState.update {
                    getMovieSocialsUseCase.getSocials(movieId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    // Empty marks the load as finished, so the social row does not wait forever.
                    movieSocialsState.update { EmptyImmutableList }
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadRatings(movie: Movie?) {
        if (movie?.isReleased != true) {
            // Don't load ratings for unreleased movies
            return
        }

        viewModelScope.launch {
            try {
                movieRatingsState.update {
                    getExternalRatingsUseCase.getExternalRatings(movieId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadCreator() {
        viewModelScope.launch {
            try {
                movieCreatorState.update {
                    getMovieDirectorUseCase.getDirector(movieId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun addToCheckIn() {
        if (isReady()) progress.addToCheckIn()
    }

    fun addToWatched(customDate: DateSelectionResult? = null) {
        if (isReady()) progress.addToWatched(customDate)
    }

    fun removeFromWatched() {
        if (isReady()) progress.removeFromWatched()
    }

    fun toggleWatchlist() {
        val movie = movieState.value ?: return
        if (isReady()) progress.toggleWatchlist(movie)
    }

    fun toggleFavorite(add: Boolean) {
        ratings.toggleFavorite(movieState.value, add)
    }

    fun addRating(newRating: Int) {
        ratings.addRating(newRating)
    }

    fun removeRating() {
        ratings.removeRating()
    }

    private fun isReady(): Boolean {
        return movieState.value != null && !loadingState.value.isLoading
    }

    // Misc

    fun logTrailer() {
        val movie = movieState.value ?: return
        analytics.playback.logTrailer(movie.ids.slug.value)
    }

    fun logLightsaber(ignited: Boolean) {
        analytics.logLightsaber(ignited = ignited, mediaType = "movie")
    }

    fun logExtra(extra: ExtraVideo) {
        val movie = movieState.value ?: return
        analytics.playback.logExtras(slug = movie.ids.slug.value, type = extra.type)
    }

    fun clearInfo() {
        infoState.update { null }
    }

    fun clearNotePrompt() {
        notePromptState.update { false }
    }

    fun clearWatchlistPrompt() {
        watchlistPromptState.update { false }
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        movieState,
        movieRatingsState,
        movieCreatorState,
        progress.progress,
        ratings.userRating,
        movieTranslationState,
        movieSocialsState,
        loadingState,
        progress.loadingProgress,
        progress.loadingLists,
        ratings.loadingFavorite,
        infoState,
        errorState,
        sessionManager.observeProfile(),
        lightsaberState,
        notePromptState,
        watchlistPromptState,
    ) { state ->
        MovieDetailsState(
            movie = state[0] as Movie?,
            movieRatings = state[1] as ExternalRating?,
            movieCreator = state[2] as Person?,
            movieProgress = state[3] as MovieDetailsState.ProgressState?,
            movieUserRating = state[4] as UserRatingsState?,
            movieTranslation = state[5] as MediaTranslation?,
            movieSocials = state[6] as ImmutableList<MediaSocialActivity>?,
            loading = state[7] as LoadingState,
            loadingProgress = state[8] as LoadingState,
            loadingLists = state[9] as LoadingState,
            loadingFavorite = state[10] as LoadingState,
            info = state[11] as StringResource?,
            error = state[12] as Exception?,
            user = state[13] as User?,
            lightsaber = state[14] as Boolean,
            notePrompt = state[15] as Boolean,
            watchlistPrompt = state[16] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
