package tv.trakt.trakt.core.summary.shows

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
import tv.trakt.trakt.common.data.local.EpisodeLocalSource
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.ExtraVideo
import tv.trakt.trakt.common.model.MediaType.Show
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.summary.helpers.hasLightsaber
import tv.trakt.trakt.core.summary.shows.ShowDetailsState.UserRatingsState
import tv.trakt.trakt.core.summary.shows.delegates.ShowProgressDelegate
import tv.trakt.trakt.core.summary.shows.delegates.ShowUserRatingDelegate
import tv.trakt.trakt.core.summary.shows.features.actors.usecases.GetShowCreatorUseCase
import tv.trakt.trakt.core.summary.shows.features.socials.GetShowSocialsUseCase
import tv.trakt.trakt.core.summary.shows.navigation.ShowDetailsDestination
import tv.trakt.trakt.core.summary.shows.usecases.GetShowDetailsUseCase
import tv.trakt.trakt.core.summary.shows.usecases.GetShowRatingsUseCase
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
internal class ShowDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val getDetailsUseCase: GetShowDetailsUseCase,
    private val getExternalRatingsUseCase: GetShowRatingsUseCase,
    private val getShowCreatorUseCase: GetShowCreatorUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val getShowSocialsUseCase: GetShowSocialsUseCase,
    private val episodeLocalSource: EpisodeLocalSource,
    private val dataChanges: DataChanges,
    private val sessionManager: SessionManager,
    private val analytics: Analytics,
    progressFactory: ShowProgressDelegate.Factory,
    ratingsFactory: ShowUserRatingDelegate.Factory,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<ShowDetailsDestination>()
    private val showId = destination.showId.toTraktId()

    private val initialState = ShowDetailsState()
    private val origin = ChangeOrigin.unique()

    private val showState = MutableStateFlow(initialState.show)
    private val showRatingsState = MutableStateFlow(initialState.showRatings)
    private val showCreatorsState = MutableStateFlow(initialState.showCreators)
    private val showTranslationState = MutableStateFlow(initialState.showTranslation)
    private val showSocialsState = MutableStateFlow(initialState.showSocials)
    private val navigateEpisodeState = MutableStateFlow(initialState.navigateEpisode)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val infoState = MutableStateFlow(initialState.info)
    private val notePromptState = MutableStateFlow(initialState.notePrompt)
    private val watchlistPromptState = MutableStateFlow(initialState.watchlistPrompt)
    private val errorState = MutableStateFlow(initialState.error)
    private val lightsaberState = MutableStateFlow(initialState.lightsaber)

    private val progress = progressFactory.create(
        scope = viewModelScope,
        showId = showId,
        origin = origin,
        onInfo = { info -> infoState.update { info } },
        onWatchlistAdded = { watchlistPromptState.update { true } },
        onError = { error -> errorState.update { error } },
        currentShow = { showState.value },
    )
    private val ratings = ratingsFactory.create(
        scope = viewModelScope,
        showId = showId,
        origin = origin,
        onInfo = { info -> infoState.update { info } },
        onError = { error -> errorState.update { error } },
        onFavoriteAdded = { notePromptState.update { true } },
    )

    init {
        loadData()
        progress.load()
        ratings.load()
        observeData()
        observeLists()
        observeRatings()

        analytics.logScreenView(
            screenName = "show_details",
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
                progress.load(
                    ignoreErrors = true,
                )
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
                var show = getDetailsUseCase.getLocalShow(showId)
                if (show == null) {
                    loadingState.update { Loading }
                    show = getDetailsUseCase.getShow(
                        showId = showId,
                    )
                }
                showState.update { show }
                progress.setAired(show.airedEpisodes)
                lightsaberState.update { hasLightsaber(show.title) }

                loadTranslations()
                loadRatings(show)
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

    private fun loadRatings(show: Show?) {
        if (show?.isReleased != true) {
            // Don't load ratings for unreleased shows
            return
        }
        viewModelScope.launch {
            try {
                showRatingsState.update {
                    getExternalRatingsUseCase.getExternalRatings(showId)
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
                showCreatorsState.update {
                    getShowCreatorUseCase.getCreators(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadTranslations() {
        viewModelScope.launch {
            try {
                showTranslationState.update {
                    getLocalizedTitlesUseCase.getShowTranslation(showId)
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
                showSocialsState.update {
                    getShowSocialsUseCase.getSocials(showId)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    // Empty marks the load as finished, so the social row does not wait forever.
                    showSocialsState.update { EmptyImmutableList }
                    Timber.recordError(error)
                }
            }
        }
    }

    fun addToWatched(
        watchAgain: Boolean,
        customDate: DateSelectionResult? = null,
    ) {
        if (isReady()) progress.addToWatched(watchAgain, customDate)
    }

    fun removeFromWatched() {
        if (isReady()) progress.removeFromWatched()
    }

    fun toggleWatchlist() {
        val show = showState.value ?: return
        if (isReady()) progress.toggleWatchlist(show)
    }

    fun toggleFavorite(add: Boolean) {
        ratings.toggleFavorite(showState.value, add)
    }

    fun addRating(newRating: Int) {
        ratings.addRating(newRating)
    }

    fun removeRating() {
        ratings.removeRating()
    }

    private fun isReady(): Boolean {
        return showState.value != null && !loadingState.value.isLoading
    }

    // Misc

    fun navigateToEpisode(
        show: Show,
        episode: Episode,
    ) {
        if (navigateEpisodeState.value != null ||
            loadingState.value.isLoading ||
            progress.loadingProgress.value.isLoading ||
            progress.loadingLists.value.isLoading
        ) {
            return
        }

        viewModelScope.launch {
            episodeLocalSource.upsertEpisodes(listOf(episode))

            navigateEpisodeState.update {
                Pair(show.ids.trakt, episode)
            }
        }
    }

    fun logTrailer() {
        val show = showState.value ?: return
        analytics.playback.logTrailer(show.ids.slug.value)
    }

    fun logLightsaber(ignited: Boolean) {
        analytics.logLightsaber(ignited = ignited, mediaType = "show")
    }

    fun logExtra(extra: ExtraVideo) {
        val show = showState.value ?: return
        analytics.playback.logExtras(slug = show.ids.slug.value, type = extra.type)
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

    fun clearNavigation() {
        navigateEpisodeState.update { null }
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        showState,
        showRatingsState,
        ratings.userRating,
        showCreatorsState,
        progress.progress,
        showTranslationState,
        showSocialsState,
        navigateEpisodeState,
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
        ShowDetailsState(
            show = state[0] as Show?,
            showRatings = state[1] as ExternalRating?,
            showUserRating = state[2] as UserRatingsState?,
            showCreators = state[3] as ImmutableList<Person>?,
            showProgress = state[4] as ShowDetailsState.ProgressState?,
            showTranslation = state[5] as MediaTranslation?,
            showSocials = state[6] as ImmutableList<MediaSocialActivity>?,
            navigateEpisode = state[7] as Pair<TraktId, Episode>?,
            loading = state[8] as LoadingState,
            loadingProgress = state[9] as LoadingState,
            loadingLists = state[10] as LoadingState,
            loadingFavorite = state[11] as LoadingState,
            info = state[12] as StringResource?,
            error = state[13] as Exception?,
            user = state[14] as User?,
            lightsaber = state[15] as Boolean,
            notePrompt = state[16] as Boolean,
            watchlistPrompt = state[17] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
