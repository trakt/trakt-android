package tv.trakt.trakt.core.discover.sections.all

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaMode.Media
import tv.trakt.trakt.common.model.MediaMode.Movies
import tv.trakt.trakt.common.model.MediaMode.Shows
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.discover.DiscoverItem
import tv.trakt.trakt.common.model.discover.DiscoverItem.MovieItem
import tv.trakt.trakt.common.model.discover.DiscoverItem.ShowItem
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.discover.DiscoverSection.Recommended
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.core.discover.DiscoverConfig.DEFAULT_ALL_LIMIT
import tv.trakt.trakt.core.discover.sections.all.navigation.DiscoverDestination
import tv.trakt.trakt.core.discover.sections.all.usecases.GetAllDiscoverMoviesUseCase
import tv.trakt.trakt.core.discover.sections.all.usecases.GetAllDiscoverShowsUseCase
import tv.trakt.trakt.core.discover.usecases.GetDiscoverMediaUseCase
import tv.trakt.trakt.core.filters.data.GlobalFilterManager
import tv.trakt.trakt.core.home.sections.recommended.model.FollowedComingSoon
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode.ComingSoon
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode.OutNow
import tv.trakt.trakt.core.home.sections.recommended.usecase.GetAnticipatedRecommendationsUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.GetFollowedComingSoonUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.HideRecommendedMovieUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.HideRecommendedShowUseCase
import tv.trakt.trakt.core.home.sections.recommended.usecase.RecommendedModeUseCase
import tv.trakt.trakt.core.settings.usecases.SeasonalThemeUseCase

@Suppress("UNCHECKED_CAST")
internal class AllDiscoverViewModel(
    savedStateHandle: SavedStateHandle,
    private val analytics: Analytics,
    private val sessionManager: SessionManager,
    private val filterManager: GlobalFilterManager,
    private val getShowsUseCase: GetAllDiscoverShowsUseCase,
    private val getMoviesUseCase: GetAllDiscoverMoviesUseCase,
    private val getDiscoverMediaUseCase: GetDiscoverMediaUseCase,
    private val hideRecommendedShowUseCase: HideRecommendedShowUseCase,
    private val hideRecommendedMovieUseCase: HideRecommendedMovieUseCase,
    private val getAnticipatedRecommendationsUseCase: GetAnticipatedRecommendationsUseCase,
    private val getFollowedComingSoonUseCase: GetFollowedComingSoonUseCase,
    private val recommendedModeUseCase: RecommendedModeUseCase,
    private val collectionStateProvider: CollectionStateProvider,
    private val seasonalThemeUseCase: SeasonalThemeUseCase,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<DiscoverDestination>()
    private val initialState = AllDiscoverState()

    private val filterState = MutableStateFlow(filterManager.getFilter())
    private val typeState = MutableStateFlow(destination.source)
    private val itemsState = MutableStateFlow(initialState.items)
    private val followedPeopleState = MutableStateFlow(initialState.followedPeople)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val loadingMoreState = MutableStateFlow(initialState.loadingMore)
    private val errorState = MutableStateFlow(initialState.error)
    private val recommendedModeState = MutableStateFlow(initialState.recommendedMode)

    private var dataJob: Job? = null
    private var pages = 1
    private var hasMoreData = false

    init {
        loadInitialData()

        observeFilters()
        observeSeasonalTheme()
        observeData()
        observeRecommendedMode()
        observeFollowedOutdated()

        analytics.logScreenView(
            screenName = "all_discover_${destination.source.name.lowercase()}",
        )
    }

    private fun observeFilters() {
        filterManager.observeFilter()
            .onEach { value ->
                filterState.update { value }
                loadData()
            }
            .launchIn(viewModelScope)
    }

    private fun observeSeasonalTheme() {
        seasonalThemeUseCase.observeActive()
            .distinctUntilChanged()
            .drop(1)
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    private fun observeRecommendedMode() {
        if (destination.source != Recommended) {
            return
        }
        recommendedModeUseCase.observeMode()
            .drop(1)
            .onEach { savedMode ->
                val previous = recommendedModeState.value
                val mode = savedMode?.let { previous ?: it }
                recommendedModeState.update { mode }
                if ((previous ?: OutNow) != (mode ?: OutNow)) {
                    loadData()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeFollowedOutdated() {
        if (destination.source != Recommended) {
            return
        }
        getFollowedComingSoonUseCase.observeOutdated()
            .onEach {
                if (recommendedModeState.value == ComingSoon) {
                    loadData()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeData() {
        collectionStateProvider
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        dataJob = viewModelScope.launch {
            try {
                if (destination.source == Recommended) {
                    recommendedModeState.update { recommendedModeUseCase.observeMode().first() }
                }
                loadLocalData()

                val initialData = fetchInitialItems()
                itemsState.update { initialData.toImmutableList() }
                hasMoreData = initialData.isNotEmpty()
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

    private fun loadData() {
        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            try {
                loadingState.update { Loading }

                pages = 1
                hasMoreData = false

                val data = fetchItems()
                itemsState.update { data.toImmutableList() }
                hasMoreData = data.isNotEmpty()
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

    private suspend fun loadLocalData() {
        val localData = fetchLocalItems()
        itemsState.update { localData.toImmutableList() }

        if (localData.isEmpty()) {
            loadingState.update { Loading }
        }
    }

    fun loadMoreData() {
        if (itemsState.value.isNullOrEmpty() || !hasMoreData) {
            return
        }
        if (loadingMoreState.value.isLoading || loadingState.value.isLoading) {
            return
        }

        viewModelScope.launch {
            try {
                loadingMoreState.update { Loading }

                val nextData = fetchItems(page = pages + 1)
                itemsState.update { items ->
                    items
                        ?.plus(nextData)
                        ?.distinctBy { it.key }
                        ?.toImmutableList()
                }

                pages += 1
                hasMoreData = nextData.isNotEmpty()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingMoreState.update { Done }
            }
        }
    }

    private suspend fun fetchLocalItems(): List<DiscoverItem> {
        if (recommendedModeState.value == ComingSoon) {
            val followed = getFollowedComingSoonUseCase.getLocalTitles(filterState.value)
                ?: return emptyList()
            return fetchLocalComingSoon(followed)
        }
        val source = destination.source
        return when (filterState.value.mode) {
            Media -> getDiscoverMediaUseCase.getLocalMedia(source)
            Shows -> getShowsUseCase.getLocalShows(source)
            Movies -> getMoviesUseCase.getLocalMovies(source)
        }
    }

    private suspend fun fetchLocalComingSoon(followed: FollowedComingSoon): List<DiscoverItem> {
        followedPeopleState.update { followed.people }
        return followed
            .withRecommended(getAnticipatedRecommendationsUseCase.getLocalItems(filterState.value.mode))
            .map(::toDiscoverItem)
    }

    private suspend fun fetchInitialItems(): List<DiscoverItem> {
        return try {
            fetchItems()
        } catch (error: Exception) {
            error.rethrowCancellation()
            if (recommendedModeState.value == ComingSoon) {
                // Held back while loading so titles from followed people do not make the list jump.
                val followed = getFollowedComingSoonUseCase.getLocalTitles(filterState.value) ?: FollowedComingSoon()
                val cached = fetchLocalComingSoon(followed)
                itemsState.update { cached.toImmutableList() }
            }
            throw error
        }
    }

    private suspend fun fetchItems(page: Int = 1): List<DiscoverItem> {
        val filter = filterState.value
        if (recommendedModeState.value == ComingSoon) {
            return fetchComingSoon(page = page, filter = filter)
        }
        followedPeopleState.update { initialState.followedPeople }
        return when (filter.mode) {
            Media -> {
                getDiscoverMediaUseCase.getMedia(
                    section = destination.source,
                    page = page,
                    limit = DEFAULT_ALL_LIMIT,
                    skipLocal = true,
                    filters = filter,
                )
            }
            Shows -> {
                fetchShows(page = page, filter = filter)
            }
            Movies -> {
                fetchMovies(page = page, filter = filter)
            }
        }
    }

    private suspend fun fetchComingSoon(
        page: Int,
        filter: GlobalFilter,
    ): List<DiscoverItem> {
        return coroutineScope {
            val followedAsync = async {
                if (page == 1) getFollowedComingSoonUseCase.getTitles(filter) else null
            }
            val recommended = getAnticipatedRecommendationsUseCase.getItems(
                mode = filter.mode,
                limit = DEFAULT_ALL_LIMIT,
                page = page,
                skipLocal = true,
                filters = filter,
            )
            val followed = followedAsync.await()
            followed?.let { followedPeopleState.update { _ -> it.people } }

            (followed?.withRecommended(recommended) ?: recommended).map(::toDiscoverItem)
        }
    }

    private suspend fun fetchShows(
        page: Int,
        filter: GlobalFilter,
    ): List<DiscoverItem> {
        return getShowsUseCase.getShows(
            source = destination.source,
            page = page,
            filters = filter,
            skipLocal = true,
        )
    }

    private suspend fun fetchMovies(
        page: Int,
        filter: GlobalFilter,
    ): List<DiscoverItem> {
        return getMoviesUseCase.getMovies(
            source = destination.source,
            page = page,
            filters = filter,
            skipLocal = true,
        )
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
                events.emit(AllDiscoverEvent.HideError)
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
                events.emit(AllDiscoverEvent.HideError)
                loadData()
            }
        }
    }

    fun setRecommendedMode(mode: RecommendedMode) {
        if (mode == recommendedModeState.value) {
            return
        }
        analytics.logRecommendedMode(source = "all_discover_recommended", mode = mode.value)
        recommendedModeState.update { mode }
        loadData()
    }

    fun setFilter(filter: GlobalFilter) {
        filterState.update { filter }
        loadData()
    }

    val state = combine(
        typeState,
        filterState,
        collectionStateProvider.stateFlow,
        itemsState,
        loadingState,
        loadingMoreState,
        sessionManager.observeProfile(),
        errorState,
        recommendedModeState,
        followedPeopleState,
    ) { state ->
        AllDiscoverState(
            type = state[0] as DiscoverSection,
            filter = state[1] as GlobalFilter,
            collection = state[2] as UserCollectionState,
            items = state[3] as ImmutableList<DiscoverItem>?,
            loading = state[4] as LoadingState,
            loadingMore = state[5] as LoadingState,
            user = state[6] as? User,
            error = state[7] as Exception?,
            recommendedMode = state[8] as RecommendedMode?,
            followedPeople = state[9] as ImmutableMap<String, ImmutableList<Person>>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    val events: Flow<AllDiscoverEvent>
        field = MutableSharedFlow<AllDiscoverEvent>(replay = 0)
}

private fun toDiscoverItem(item: RecommendedItem): DiscoverItem {
    return when (item) {
        is RecommendedItem.ShowItem -> DiscoverItem.ShowItem(show = item.show, sources = item.sources)
        is RecommendedItem.MovieItem -> DiscoverItem.MovieItem(movie = item.movie, sources = item.sources)
    }
}
