@file:Suppress("UNCHECKED_CAST")

package tv.trakt.trakt.core.home.sections.recommended

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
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
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.observeForegroundRefresh
import tv.trakt.trakt.common.model.MediaMode.Media
import tv.trakt.trakt.common.model.MediaMode.Movies
import tv.trakt.trakt.common.model.MediaMode.Shows
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.common.model.recommended.RecommendedItem.MovieItem
import tv.trakt.trakt.common.model.recommended.RecommendedItem.ShowItem
import tv.trakt.trakt.core.discover.DiscoverConfig.DEFAULT_SECTION_LIMIT
import tv.trakt.trakt.core.filters.data.GlobalFilterManager
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode.ComingSoon
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode.OutNow
import tv.trakt.trakt.core.home.sections.recommended.usecase.GetAnticipatedRecommendationsUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.GetRecommendedMoviesUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.GetRecommendedShowsUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.HideRecommendedMovieUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.HideRecommendedShowUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.RecommendedFollowsUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.RecommendedModeUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.media.GetRecommendedMediaUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetSuggestedPeopleUseCase
import tv.trakt.trakt.helpers.collapsing.CollapseDelegate
import tv.trakt.trakt.helpers.collapsing.CollapsingManager
import tv.trakt.trakt.helpers.collapsing.model.CollapsingKey
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
internal class HomeRecommendedViewModel(
    collapsingManager: CollapsingManager,
    private val filterManager: GlobalFilterManager,
    private val getRecommendedShowsUseCase: GetRecommendedShowsUseCase,
    private val getRecommendedMoviesUseCase: GetRecommendedMoviesUseCase,
    private val getRecommendedMediaUseCase: GetRecommendedMediaUseCase,
    private val getAnticipatedRecommendationsUseCase: GetAnticipatedRecommendationsUseCase,
    private val recommendedFollowsUseCase: RecommendedFollowsUseCase,
    private val getFollowedPeopleUseCase: GetFollowedPeopleUseCase,
    private val getSuggestedPeopleUseCase: GetSuggestedPeopleUseCase,
    private val recommendedModeUseCase: RecommendedModeUseCase,
    private val hideRecommendedShowUseCase: HideRecommendedShowUseCase,
    private val hideRecommendedMovieUseCase: HideRecommendedMovieUseCase,
    private val appLifecycleProvider: AppLifecycleProvider,
    private val dataChanges: DataChanges,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = HomeRecommendedState()

    private val filterState = MutableStateFlow(filterManager.getFilter())
    private val collapse = CollapseDelegate(
        manager = collapsingManager,
        scope = viewModelScope,
        key = {
            when (filterState.value.mode) {
                Media -> CollapsingKey.DiscoverMediaRecommended
                Shows -> CollapsingKey.DiscoverShowsRecommended
                Movies -> CollapsingKey.DiscoverMoviesRecommended
            }
        },
    )
    private val recommendedModeState = MutableStateFlow(initialState.recommendedMode)
    private val itemsState = MutableStateFlow(initialState.items)
    private val followCardState = MutableStateFlow(initialState.hasFollowCard)
    private val followedPeopleState = MutableStateFlow(initialState.followedPeople)
    private val suggestedPeopleState = MutableStateFlow(initialState.suggestedPeople)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)

    private var dataJob: Job? = null
    private var followedPeopleJob: Job? = null
    private var suggestedPeopleJob: Job? = null

    init {
        loadData()
        observeMode()
        observeRecommendedMode()
        observeFollowedOutdated()
        observeFollowedPeople()
        observeForeground()
        observeSuggestedPeople()
    }

    private fun observeForeground() {
        appLifecycleProvider.observeForegroundRefresh()
            .onEach { loadData(ignoreErrors = true) }
            .launchIn(viewModelScope)
    }

    private fun observeSuggestedPeople() {
        dataChanges.observe(Kind.SuggestedPeople)
            .debounce(200.milliseconds)
            .onEach {
                if (suggestedPeopleJob != null) {
                    reloadSuggestedPeople()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeMode() {
        filterManager.observeFilter()
            .onEach { value ->
                filterState.update { value }
                collapse.refresh()
                loadData()
            }
            .launchIn(viewModelScope)
    }

    private fun observeRecommendedMode() {
        recommendedModeUseCase.observeMode()
            .onEach { mode ->
                val previous = recommendedModeState.value
                recommendedModeState.update { mode }
                if ((previous ?: OutNow) != (mode ?: OutNow)) {
                    loadData()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeFollowedOutdated() {
        recommendedFollowsUseCase.observeOutdated()
            .onEach { loadData(ignoreErrors = true) }
            .launchIn(viewModelScope)
    }

    private fun observeFollowedPeople() {
        getFollowedPeopleUseCase.observePeople()
            .onEach { people ->
                followedPeopleState.update {
                    people?.map { it.person }?.toImmutableList()
                }
                if (people?.isEmpty() == true && followCardState.value) {
                    loadSuggestedPeople()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadData(ignoreErrors: Boolean = false) {
        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            try {
                loadLocalData()
                loadRemoteData()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (!ignoreErrors) {
                        errorState.update { error }
                    }
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
                dataJob = null
            }
        }
    }

    private suspend fun loadLocalData() {
        val filter = filterState.value
        val localItems = when {
            recommendedModeState.value == ComingSoon -> {
                getAnticipatedRecommendationsUseCase.getLocalItems(filter.mode)
            }
            else -> {
                when (filter.mode) {
                    Media -> getRecommendedMediaUseCase.getLocalMedia()
                    Shows -> getRecommendedShowsUseCase.getLocalShows()
                    Movies -> getRecommendedMoviesUseCase.getLocalMovies()
                }
            }
        }

        if (localItems.isNotEmpty()) {
            updateFollowCard(filter, localItems)
            itemsState.update { localItems }
            loadingState.update { Done }
        } else {
            loadingState.update { Loading }
        }
    }

    private suspend fun loadRemoteData() {
        val filter = filterState.value
        val items = when {
            recommendedModeState.value == ComingSoon -> {
                getAnticipatedRecommendationsUseCase.getItems(
                    mode = filter.mode,
                    limit = DEFAULT_SECTION_LIMIT,
                    filters = filter,
                )
            }
            else -> {
                when (filter.mode) {
                    Media -> getRecommendedMediaUseCase.getMedia(filters = filter)
                    Shows -> getRecommendedShowsUseCase.getShows(filters = filter)
                    Movies -> getRecommendedMoviesUseCase.getMovies(filters = filter)
                }
            }
        }

        updateFollowCard(filter, items)
        itemsState.update { items }
    }

    private suspend fun updateFollowCard(
        filter: GlobalFilter,
        items: List<RecommendedItem>,
    ) {
        val hasRoom = recommendedModeState.value == ComingSoon || items.isNotEmpty()
        val hasFollowCard = hasRoom && recommendedFollowsUseCase.hasFollowCard(filter)
        followCardState.update { hasFollowCard }
        if (hasFollowCard) {
            loadFollowedPeople()
        }
    }

    private fun loadFollowedPeople() {
        if (followedPeopleJob?.isActive == true) {
            return
        }

        followedPeopleJob = viewModelScope.launch {
            try {
                getFollowedPeopleUseCase.loadPeopleIfMissing()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    followedPeopleState.update { it ?: EmptyImmutableList }
                    Timber.recordError(error)
                }
            }
            if (getFollowedPeopleUseCase.observePeople().value.isNullOrEmpty()) {
                loadSuggestedPeople()
            }
        }
    }

    private fun loadSuggestedPeople() {
        if (suggestedPeopleJob?.isActive == true || !suggestedPeopleState.value.isNullOrEmpty()) {
            return
        }

        reloadSuggestedPeople()
    }

    private fun reloadSuggestedPeople() {
        suggestedPeopleJob?.cancel()
        suggestedPeopleJob = viewModelScope.launch {
            try {
                val suggested = getSuggestedPeopleUseCase.getPeople()
                suggestedPeopleState.update {
                    suggested.people.map { it.person }.toImmutableList()
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    suggestedPeopleState.update { it ?: EmptyImmutableList }
                    Timber.recordError(error)
                }
            }
        }
    }

    fun logFollowCardClick() {
        analytics.logDrilldown(source = "follow-people-card", type = null)
    }

    fun hideRecommendation(show: Show) {
        viewModelScope.launch {
            try {
                itemsState.update { items ->
                    items
                        ?.filterNot { it is ShowItem && it.id == show.ids.trakt }
                        ?.toImmutableList()
                }
                hideRecommendedShowUseCase.hideShow(show.ids.trakt)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
                events.emit(HomeRecommendedEvent.HideError)
                loadData()
            }
        }
    }

    fun hideRecommendation(movie: Movie) {
        viewModelScope.launch {
            try {
                itemsState.update { items ->
                    items
                        ?.filterNot { it is MovieItem && it.id == movie.ids.trakt }
                        ?.toImmutableList()
                }
                hideRecommendedMovieUseCase.hideMovie(movie.ids.trakt)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
                events.emit(HomeRecommendedEvent.HideError)
                loadData()
            }
        }
    }

    fun setRecommendedMode(mode: RecommendedMode) {
        if (mode == recommendedModeState.value) {
            return
        }
        analytics.logRecommendedMode(source = "home", mode = mode.value)
        viewModelScope.launch {
            recommendedModeUseCase.setMode(mode)
        }
    }

    fun setCollapsed(collapsed: Boolean) {
        collapse.set(collapsed)
    }

    val state = combine(
        itemsState,
        filterState,
        collapse.state,
        loadingState,
        errorState,
        recommendedModeState,
        followCardState,
        followedPeopleState,
        suggestedPeopleState,
    ) { state ->
        HomeRecommendedState(
            items = state[0] as ImmutableList<RecommendedItem>?,
            filter = state[1] as GlobalFilter?,
            collapsed = state[2] as Boolean,
            loading = state[3] as LoadingState,
            error = state[4] as Exception?,
            recommendedMode = state[5] as RecommendedMode?,
            hasFollowCard = state[6] as Boolean,
            followedPeople = state[7] as ImmutableList<Person>?,
            suggestedPeople = state[8] as ImmutableList<Person>?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    val events: Flow<HomeRecommendedEvent>
        field = MutableSharedFlow<HomeRecommendedEvent>(replay = 0)
}
