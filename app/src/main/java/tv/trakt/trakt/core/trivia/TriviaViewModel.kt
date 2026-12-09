package tv.trakt.trakt.core.trivia

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.user.usecases.spoilers.GetSpoilerStateUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.common.model.trivia.TriviaFact
import tv.trakt.trakt.core.trivia.model.TriviaCategory
import tv.trakt.trakt.core.trivia.model.TriviaFilter
import tv.trakt.trakt.core.trivia.model.TriviaFilter.NoSpoilers
import tv.trakt.trakt.core.trivia.model.TriviaFilter.Spoilers
import tv.trakt.trakt.core.trivia.navigation.TriviaDestination
import tv.trakt.trakt.core.trivia.usecases.GetTriviaUseCase
import kotlin.time.Duration.Companion.milliseconds

internal class TriviaViewModel(
    savedStateHandle: SavedStateHandle,
    analytics: Analytics,
    private val getTriviaUseCase: GetTriviaUseCase,
    private val sessionManager: SessionManager,
    private val getSpoilerStateUseCase: GetSpoilerStateUseCase,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<TriviaDestination>()

    private val initialState = TriviaState(
        backgroundUrl = destination.mediaImage,
        mediaTitle = destination.mediaTitle,
        mediaType = destination.mediaType,
    )

    private val userState = MutableStateFlow(initialState.user)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val itemsState = MutableStateFlow(initialState.items)
    private val filterState = MutableStateFlow(initialState.filter)
    private val categoryState = MutableStateFlow(initialState.category)
    private val errorState = MutableStateFlow(initialState.error)
    private val spoilersHiddenState = MutableStateFlow(initialState.spoilersHidden)

    init {
        loadData()
        observeUser()
        observeSpoilers()

        analytics.trivia.logScreenView(
            source = destination.navSource,
        )
    }

    @OptIn(FlowPreview::class)
    private fun observeUser() {
        sessionManager.observeProfile()
            .distinctUntilChanged()
            .debounce(200.milliseconds)
            .filter {
                userState.value?.isAnyVip != it?.isAnyVip
            }
            .onEach { user ->
                userState.update { user }
                loadData()
            }
            .launchIn(viewModelScope)
    }

    private var loadDataJob: Job? = null

    private fun loadData() {
        loadDataJob?.cancel()
        loadDataJob = viewModelScope.launch {
            var loadingJob: Job? = null
            try {
                loadingJob = launch {
                    delay(300)
                    loadingState.update { LoadingState.Loading }
                }

                loadUser()
                itemsState.update {
                    val mediaId = destination.mediaId.toTraktId()
                    when (destination.mediaType) {
                        MediaType.Movie, MediaType.Show -> {
                            getTriviaUseCase.getTrivia(
                                mediaId = mediaId,
                                mediaType = destination.mediaType,
                            )
                        }

                        else -> {
                            return@launch
                        }
                    }.facts
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    // Ignore 404 errors, as they simply mean no trivia is available.
                    if (error.getHttpCode() != HTTP_ERROR_NOT_FOUND) {
                        errorState.update { error }
                        Timber.recordError(error)
                    }
                }
            } finally {
                loadingState.update { Done }
                loadingJob?.cancel()
            }
        }
    }

    private suspend fun loadUser() {
        try {
            userState.update { sessionManager.getProfile() }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    private fun observeSpoilers() {
        val mediaId = destination.mediaId.toTraktId()
        val hidden = when (destination.mediaType) {
            MediaType.Movie -> getSpoilerStateUseCase.observe().map { it.isMovieHidden(mediaId) }
            MediaType.Show -> getSpoilerStateUseCase.observeShowHidden(mediaId)
            MediaType.Season, MediaType.Episode -> return
        }

        hidden
            .distinctUntilChanged()
            .onEach { isHidden -> spoilersHiddenState.update { isHidden } }
            .catch { error -> Timber.recordError(error) }
            .launchIn(viewModelScope)
    }

    fun setFilter(filter: TriviaFilter) {
        filterState.update { current ->
            if (current == filter) null else filter
        }
    }

    fun setCategory(category: TriviaCategory?) {
        categoryState.update { category }
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        userState,
        loadingState,
        itemsState,
        filterState,
        categoryState,
        errorState,
        spoilersHiddenState,
    ) { state ->
        val items = state[2] as ImmutableList<TriviaFact>?
        val filter = state[3] as TriviaFilter?

        val spoilerItems = when (filter) {
            null -> items
            NoSpoilers -> items?.filter { !it.spoiler }
            Spoilers -> items?.filter { it.spoiler }
        }

        val categories = spoilerItems
            ?.mapNotNull { TriviaCategory.fromValue(it.category) }
            ?.distinct()
            ?.toImmutableList()

        val category = (state[4] as TriviaCategory?)
            ?.takeIf { categories?.contains(it) == true }

        TriviaState(
            user = state[0] as User?,
            loading = state[1] as LoadingState,
            items = items,
            filteredItems = spoilerItems
                ?.filter { category == null || it.category == category.value }
                ?.toImmutableList(),
            filter = filter,
            categories = categories,
            category = category,
            backgroundUrl = initialState.backgroundUrl,
            mediaTitle = initialState.mediaTitle,
            mediaType = initialState.mediaType,
            error = state[5] as Exception?,
            spoilersHidden = state[6] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
