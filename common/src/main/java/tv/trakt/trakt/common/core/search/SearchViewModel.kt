package tv.trakt.trakt.common.core.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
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
import tv.trakt.trakt.common.core.search.SearchState.SearchResult
import tv.trakt.trakt.common.core.search.SearchState.UserState
import tv.trakt.trakt.common.core.search.model.SearchFilter.Lists
import tv.trakt.trakt.common.core.search.model.SearchFilter.Media
import tv.trakt.trakt.common.core.search.model.SearchFilter.Movies
import tv.trakt.trakt.common.core.search.model.SearchFilter.People
import tv.trakt.trakt.common.core.search.model.SearchFilter.Shows
import tv.trakt.trakt.common.core.search.model.SearchInput
import tv.trakt.trakt.common.core.search.model.SearchItem
import tv.trakt.trakt.common.core.search.usecase.GetBirthdayPeopleUseCase
import tv.trakt.trakt.common.core.search.usecase.GetSearchResultsUseCase
import tv.trakt.trakt.common.core.search.usecase.popular.GetPopularSearchUseCase
import tv.trakt.trakt.common.core.search.usecase.popular.PostUserSearchUseCase
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserLikedListsUseCase
import tv.trakt.trakt.common.data.local.ListsLikedLocalSource
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.PeopleLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.nowUtc
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.toTraktId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
class SearchViewModel internal constructor(
    private val getPopularSearchesUseCase: GetPopularSearchUseCase,
    private val postUserSearchUseCase: PostUserSearchUseCase,
    private val getSearchResultsUseCase: GetSearchResultsUseCase,
    private val getBirthdayPeopleUseCase: GetBirthdayPeopleUseCase,
    private val loadUserLikedListsUseCase: LoadUserLikedListsUseCase,
    private val showLocalSource: ShowLocalSource,
    private val movieLocalSource: MovieLocalSource,
    private val peopleLocalSource: PeopleLocalSource,
    private val likedListsLocalSource: ListsLikedLocalSource,
    private val collectionStateProvider: CollectionStateProvider,
    private val sessionManager: SessionManager,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = SearchState()

    private val inputState = MutableStateFlow(initialState.input)
    private val popularLoadingState = MutableStateFlow(initialState.popularLoading)
    private val popularResultState = MutableStateFlow(initialState.popularResults)
    private val searchResultState = MutableStateFlow(initialState.searchResult)
    private val navigateShowState = MutableStateFlow(initialState.navigateShow)
    private val navigateMovieState = MutableStateFlow(initialState.navigateMovie)
    private val navigatePersonState = MutableStateFlow(initialState.navigatePerson)
    private val navigateListState = MutableStateFlow(initialState.navigateList)
    private val searchingState = MutableStateFlow(initialState.searching)
    private val userState = MutableStateFlow(initialState.user)
    private val userLikedListsState = MutableStateFlow(emptySet<TraktId>().toImmutableSet())
    private val errorState = MutableStateFlow(initialState.error)

    private var initialJob: Job? = null
    private var searchJob: Job? = null

    init {
        loadInitialData()
        loadLikedLists()

        observeUser()
        observeCollection()
        observeLists()

        analytics.logScreenView(
            screenName = "search",
        )
    }

    private fun observeUser() {
        viewModelScope.launch {
            sessionManager.observeProfile()
                .distinctUntilChanged()
                .collect { user ->
                    userState.update {
                        UserState(
                            user = user,
                            loading = LoadingState.Done,
                        )
                    }
                }
        }
    }

    private fun observeCollection() {
        collectionStateProvider
            .launchIn(viewModelScope)
    }

    private fun observeLists() {
        likedListsLocalSource.observeUpdates()
            .distinctUntilChanged()
            .debounce(200.milliseconds)
            .onEach { loadLikedLists() }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            try {
                loadLocalPopularSearches()
                loadPopularSearches()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    searchingState.update { false }
                    popularLoadingState.update { LoadingState.Done }
                    Timber.recordError(error)
                }
            }
        }
    }

    private suspend fun loadLocalPopularSearches() {
        return coroutineScope {
            if (searchingState.value) {
                return@coroutineScope
            }

            val showsAsync = async {
                getPopularSearchesUseCase.getLocalShows()
            }
            val moviesAsync = async {
                getPopularSearchesUseCase.getLocalMovies()
            }
            val peopleAsync = async {
                var localPeople = getBirthdayPeopleUseCase.getLocalPeople()
                if (localPeople.firstOrNull()?.birthday?.monthValue != nowUtc().monthValue) {
                    // If the month of the first person's birthday is not the current month, local data is outdated.
                    // Clear it to fetch fresh.
                    localPeople = emptyList<Person>().toImmutableList()
                }
                localPeople
            }
            val listsAsync = async {
                getPopularSearchesUseCase.getLocalLists()
            }

            val filter = inputState.value.filter
            val shows = when (filter) {
                in arrayOf(Media, Shows) -> showsAsync.await()
                else -> emptyList()
            }
            val movies = when (filter) {
                in arrayOf(Media, Movies) -> moviesAsync.await()
                else -> emptyList()
            }
            val people = when (filter) {
                in arrayOf(People) -> peopleAsync.await()
                else -> emptyList()
            }
            val lists = when (filter) {
                in arrayOf(Lists) -> listsAsync.await()
                else -> emptyList()
            }

            val results = when (filter) {
                Lists -> {
                    SearchResult(
                        items = lists
                            .asyncMap {
                                SearchItem.List(
                                    list = it.list,
                                    liked = userLikedListsState.value.contains(it.list.ids.trakt),
                                )
                            }
                            .toImmutableList(),
                    )
                }

                People -> {
                    SearchResult(
                        items = people
                            .asyncMap {
                                SearchItem.Person(
                                    rank = 0,
                                    person = it,
                                    showBirthday = true,
                                )
                            }
                            .toImmutableList(),
                    )
                }

                else -> {
                    SearchResult(
                        items = buildList {
                            val showItems = shows.asyncMap {
                                SearchItem.Show(
                                    rank = it.rank.toLong(),
                                    show = it.show,
                                )
                            }
                            val movieItems = movies.asyncMap {
                                SearchItem.Movie(
                                    rank = it.rank.toLong(),
                                    movie = it.movie,
                                )
                            }
                            addAll(showItems)
                            addAll(movieItems)
                        }
                            .sortedByDescending { it.rank }
                            .toImmutableList(),
                    )
                }
            }

            popularResultState.update { results }
        }
    }

    private suspend fun loadPopularSearches() {
        return coroutineScope {
            if (searchingState.value) {
                return@coroutineScope
            }

            popularLoadingState.update { LoadingState.Loading }

            val showsAsync = async {
                if (getPopularSearchesUseCase.isLocalShowsValid()) {
                    getPopularSearchesUseCase.getLocalShows()
                } else {
                    getPopularSearchesUseCase.getShows()
                }
            }
            val moviesAsync = async {
                if (getPopularSearchesUseCase.isLocalMoviesValid()) {
                    getPopularSearchesUseCase.getLocalMovies()
                } else {
                    getPopularSearchesUseCase.getMovies()
                }
            }
            val peopleAsync = async {
                if (getBirthdayPeopleUseCase.isLocalPeopleValid()) {
                    getBirthdayPeopleUseCase.getLocalPeople()
                } else {
                    getBirthdayPeopleUseCase.getPeople()
                }
            }
            val listsAsync = async {
                if (getPopularSearchesUseCase.isLocalListsValid()) {
                    getPopularSearchesUseCase.getLocalLists()
                } else {
                    getPopularSearchesUseCase.getLists()
                }
            }

            val filter = inputState.value.filter
            val shows = when (filter) {
                in arrayOf(Media, Shows) -> showsAsync.await()
                else -> emptyList()
            }
            val movies = when (filter) {
                in arrayOf(Media, Movies) -> moviesAsync.await()
                else -> emptyList()
            }
            val people = when (filter) {
                in arrayOf(People) -> peopleAsync.await()
                else -> emptyList()
            }
            val lists = when (filter) {
                in arrayOf(Lists) -> listsAsync.await()
                else -> emptyList()
            }

            val results = when (filter) {
                Lists -> {
                    SearchResult(
                        items = lists
                            .asyncMap {
                                SearchItem.List(
                                    list = it.list,
                                    liked = userLikedListsState.value.contains(it.list.ids.trakt),
                                )
                            }
                            .toImmutableList(),
                    )
                }
                People -> {
                    SearchResult(
                        items = people
                            .asyncMap {
                                SearchItem.Person(
                                    rank = 0,
                                    person = it,
                                    showBirthday = true,
                                )
                            }
                            .toImmutableList(),
                    )
                }
                else -> {
                    SearchResult(
                        items = buildList {
                            val showItems = shows.asyncMap {
                                SearchItem.Show(
                                    rank = it.rank.toLong(),
                                    show = it.show,
                                )
                            }
                            val movieItems = movies.asyncMap {
                                SearchItem.Movie(
                                    rank = it.rank.toLong(),
                                    movie = it.movie,
                                )
                            }
                            addAll(showItems)
                            addAll(movieItems)
                        }
                            .sortedByDescending { it.rank }
                            .toImmutableList(),
                    )
                }
            }

            popularResultState.update { results }
            popularLoadingState.update { LoadingState.Done }
        }
    }

    private fun loadLikedLists() {
        fun mapLikeResults(results: SearchResult?): SearchResult? {
            return results?.copy(
                items = results.items?.map { item ->
                    if (item is SearchItem.List) {
                        val isLiked = userLikedListsState.value.contains(item.list.ids.trakt)
                        item.copy(liked = isLiked)
                    } else {
                        item
                    }
                }?.toImmutableList(),
            )
        }

        viewModelScope.launch {
            try {
                userLikedListsState.update {
                    loadUserLikedListsUseCase.loadIfNeeded().keys
                }
                searchResultState.update(::mapLikeResults)
                popularResultState.update(::mapLikeResults)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun reloadPopularSearches() {
        initialJob = viewModelScope.launch {
            try {
                popularResultState.update { null }
                loadLocalPopularSearches()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            }
        }
    }

    fun updateSearch(searchInput: SearchInput) {
        val currentFilter = inputState.value.filter
        val currentQuery = inputState.value.query

        if (currentFilter != searchInput.filter) {
            searchResultState.update { null }
            popularResultState.update { null }
        }
        inputState.update { searchInput }

        if (currentFilter != searchInput.filter || currentQuery != searchInput.query) {
            errorState.update { null }
        }

        if (currentFilter != searchInput.filter) {
            clearJobs()
            onSearchQuery(searchInput.query, Duration.ZERO)
        }

        if (currentQuery != searchInput.query) {
            clearJobs()
            onSearchQuery(searchInput.query)
        }
    }

    private fun onSearchQuery(
        query: String,
        debounce: Duration = 350.milliseconds,
    ) {
        if (query.isBlank()) {
            searchingState.update { false }
            searchResultState.update { null }
            reloadPopularSearches()
            return
        }

        searchJob = viewModelScope.launch {
            try {
                searchingState.update { true }
                delay(debounce) // Debounce user input

                val filter = inputState.value.filter
                val results = when (filter) {
                    Media -> getSearchResultsUseCase.getSearchResults(query)
                    Shows -> getSearchResultsUseCase.getShowsSearchResults(query)
                    Movies -> getSearchResultsUseCase.getMoviesSearchResults(query)
                    People -> getSearchResultsUseCase.getPeopleSearchResults(query)
                    Lists -> getSearchResultsUseCase.getListsSearchResults(query)
                }

                searchResultState.update {
                    SearchResult(
                        items = results
                            .map {
                                when {
                                    it.show != null -> {
                                        SearchItem.Show(
                                            rank = it.score,
                                            show = Show.fromDto(requireNotNull(it.show)),
                                        )
                                    }
                                    it.movie != null -> {
                                        SearchItem.Movie(
                                            rank = it.score,
                                            movie = Movie.fromDto(requireNotNull(it.movie)),
                                        )
                                    }
                                    it.person != null -> {
                                        SearchItem.Person(
                                            rank = it.score,
                                            person = Person.fromDto(requireNotNull(it.person)),
                                        )
                                    }
                                    it.list != null -> {
                                        val list = requireNotNull(it.list)
                                        SearchItem.List(
                                            list = CustomList.fromDto(list),
                                            liked = userLikedListsState.value
                                                .contains(list.ids.trakt.toTraktId()),
                                        )
                                    }
                                    else -> {
                                        throw Error("Unexpected null show and movie")
                                    }
                                }
                            }.toImmutableList(),
                    )
                }
                analytics.logSearch(mode = filter.name)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                searchingState.update { false }
            }
        }
    }

    fun navigateToShow(show: Show) {
        if (navigateShowState.value != null ||
            navigateMovieState.value != null ||
            navigatePersonState.value != null ||
            navigateListState.value != null
        ) {
            return
        }

        viewModelScope.launch {
            showLocalSource.upsertShows(listOf(show))
            navigateShowState.update { show }
            postUserSearch(show)
        }
    }

    fun navigateToMovie(movie: Movie) {
        if (navigateShowState.value != null ||
            navigateMovieState.value != null ||
            navigatePersonState.value != null ||
            navigateListState.value != null
        ) {
            return
        }

        viewModelScope.launch {
            movieLocalSource.upsertMovies(listOf(movie))
            navigateMovieState.update { movie }
            postUserSearch(movie)
        }
    }

    fun navigateToPerson(person: Person) {
        if (navigateShowState.value != null ||
            navigateMovieState.value != null ||
            navigatePersonState.value != null ||
            navigateListState.value != null
        ) {
            return
        }

        viewModelScope.launch {
            peopleLocalSource.upsertPeople(listOf(person))
            navigatePersonState.update { person }
            postUserSearch(person)
        }
    }

    fun navigateToList(list: CustomList) {
        if (navigateShowState.value != null ||
            navigateMovieState.value != null ||
            navigatePersonState.value != null ||
            navigateListState.value != null
        ) {
            return
        }

        viewModelScope.launch {
            navigateListState.update { list }
            postUserSearch(list)
        }
    }

    private fun postUserSearch(show: Show) {
        viewModelScope.launch {
            try {
                if (inputState.value.query.isBlank()) {
                    return@launch
                }
                postUserSearchUseCase.postShowUserSearch(
                    showId = show.ids.trakt,
                    query = inputState.value.query,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun postUserSearch(movie: Movie) {
        viewModelScope.launch {
            try {
                if (inputState.value.query.isBlank()) {
                    return@launch
                }
                postUserSearchUseCase.postMovieUserSearch(
                    movieId = movie.ids.trakt,
                    query = inputState.value.query,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun postUserSearch(person: Person) {
        viewModelScope.launch {
            try {
                if (inputState.value.query.isBlank()) {
                    return@launch
                }
                postUserSearchUseCase.postPersonUserSearch(
                    personId = person.ids.trakt,
                    query = inputState.value.query,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun postUserSearch(list: CustomList) {
        viewModelScope.launch {
            try {
                if (inputState.value.query.isBlank()) {
                    return@launch
                }
                postUserSearchUseCase.postListUserSearch(
                    listId = list.ids.trakt,
                    query = inputState.value.query,
                )
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun clearNavigation() {
        navigateShowState.update { null }
        navigateMovieState.update { null }
        navigatePersonState.update { null }
        navigateListState.update { null }
    }

    private fun clearJobs() {
        searchJob?.cancel()
        initialJob?.cancel()

        searchJob = null
        initialJob = null
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        inputState,
        searchResultState,
        popularLoadingState,
        popularResultState,
        collectionStateProvider.stateFlow,
        navigateShowState,
        navigateMovieState,
        navigatePersonState,
        navigateListState,
        searchingState,
        userState,
        errorState,
    ) { state ->
        SearchState(
            input = state[0] as SearchInput,
            searchResult = state[1] as SearchResult?,
            popularLoading = state[2] as LoadingState,
            popularResults = state[3] as SearchResult?,
            collection = state[4] as UserCollectionState,
            navigateShow = state[5] as Show?,
            navigateMovie = state[6] as Movie?,
            navigatePerson = state[7] as Person?,
            navigateList = state[8] as CustomList?,
            searching = state[9] as Boolean,
            user = state[10] as UserState,
            error = state[11] as Exception?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
