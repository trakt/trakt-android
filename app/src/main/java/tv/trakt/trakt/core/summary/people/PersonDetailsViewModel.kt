package tv.trakt.trakt.core.summary.people

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.toSlugId
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.filters.data.GlobalFilterManager
import tv.trakt.trakt.core.people.follow.helpers.PersonFollowDelegate
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase
import tv.trakt.trakt.core.people.usecases.GetPersonCreditsUseCase
import tv.trakt.trakt.core.people.usecases.GetPersonUseCase
import tv.trakt.trakt.core.summary.movies.usecases.GetMovieDetailsUseCase
import tv.trakt.trakt.core.summary.people.model.PersonCreditItem
import tv.trakt.trakt.core.summary.people.model.PersonLinkType
import tv.trakt.trakt.core.summary.people.navigation.PersonDestination
import tv.trakt.trakt.core.summary.shows.usecases.GetShowDetailsUseCase
import java.net.HttpURLConnection.HTTP_NOT_FOUND

internal class PersonDetailsViewModel(
    private val analytics: Analytics,
    savedStateHandle: SavedStateHandle,
    private val sessionManager: SessionManager,
    private val getPersonUseCase: GetPersonUseCase,
    private val getPersonCreditsUseCase: GetPersonCreditsUseCase,
    private val getShowDetailsUseCase: GetShowDetailsUseCase,
    private val getMovieDetailsUseCase: GetMovieDetailsUseCase,
    private val showLocalSource: ShowLocalSource,
    private val movieLocalSource: MovieLocalSource,
    private val collectionStateProvider: CollectionStateProvider,
    private val filterManager: GlobalFilterManager,
    private val observeFollowEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
    private val getFollowedPeopleUseCase: GetFollowedPeopleUseCase,
    followPersonUseCase: FollowPersonUseCase,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<PersonDestination>()
    private val initialState = PersonDetailsState()

    private val follow = PersonFollowDelegate(
        followPersonUseCase = followPersonUseCase,
        scope = viewModelScope,
        source = "person",
    )

    private val loadingDetailsState = MutableStateFlow(initialState.loadingDetails)
    private val loadingCreditsState = MutableStateFlow(initialState.loadingCredits)

    private val personDetailsState = MutableStateFlow(initialState.personDetails)
    private val personBackdropState = MutableStateFlow(destination.backdropUrl)
    private val preferredCreditsFilterState = MutableStateFlow(destination.creditsFilter)
    private val personShowCreditsState = MutableStateFlow(initialState.personShowCredits)
    private val personMovieCreditsState = MutableStateFlow(initialState.personMovieCredits)
    private val filterState = MutableStateFlow(filterManager.getFilter())

    private val navigateShowState = MutableStateFlow(initialState.navigateShow)
    private val navigateMovieState = MutableStateFlow(initialState.navigateMovie)
    private val errorState = MutableStateFlow(initialState.error)
    private val spoilersHiddenState = MutableStateFlow(initialState.spoilersHidden)
    private val followEnabledState = MutableStateFlow(initialState.followEnabled)
    private val pendingFollowState = MutableStateFlow(initialState.pendingFollow)

    private var mediaLinkJob: Job? = null
    private var creditsJob: Job? = null

    val followMessages = follow.messages

    init {
        loadData()
        observeSpoilers()
        observeCollection()
        observeFilter()
        observeFollowEnabled()

        analytics.logScreenView(
            screenName = "person_details",
        )
    }

    private fun observeCollection() {
        collectionStateProvider
            .launchIn(viewModelScope)
    }

    private fun observeFilter() {
        filterManager.observeFilter()
            .filter { it != filterState.value }
            .onEach(::setFilter)
            .launchIn(viewModelScope)
    }

    fun setFilter(filter: GlobalFilter) {
        filterState.update { filter }
        personDetailsState.value?.let { loadPersonCredits(it.ids.trakt) }
    }

    private fun observeSpoilers() {
        sessionManager.observeProfile()
            .map { it?.settings?.hideSpoilers == true }
            .distinctUntilChanged()
            .onEach { enabled -> spoilersHiddenState.update { enabled } }
            .launchIn(viewModelScope)
    }

    private fun observeFollowEnabled() {
        observeFollowEnabledUseCase.observeEnabled()
            .onEach { enabled ->
                if (enabled) {
                    loadFollowedPeople()
                }
                followEnabledState.update { enabled }
            }
            .launchIn(viewModelScope)
    }

    private suspend fun loadFollowedPeople() {
        try {
            getFollowedPeopleUseCase.loadPeopleIfMissing()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    fun setFollowed(followed: Boolean) {
        val person = personDetailsState.value
        if (person == null || pendingFollowState.value != null) {
            return
        }

        pendingFollowState.update { followed }
        viewModelScope.launch {
            try {
                follow.setFollowed(person = person, followed = followed).join()
            } finally {
                pendingFollowState.update { null }
            }
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            loadingDetailsState.update { LoadingState.Loading }

            val person = try {
                loadPerson()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
                loadingDetailsState.update { LoadingState.Done }
                return@launch
            }

            personDetailsState.update { person }

            loadPersonDetails(person.ids.trakt)
            loadingDetailsState.update { LoadingState.Done }

            loadPersonCredits(person.ids.trakt)
        }
    }

    private suspend fun loadPerson(): Person {
        destination.personSlug?.let {
            return getPersonUseCase.getPersonDetails(it.toSlugId())
        }

        val personId = checkNotNull(destination.personId) {
            "PersonDestination requires a personId or personSlug"
        }
        return getPersonUseCase.getPerson(personId.toTraktId())
    }

    private suspend fun loadPersonDetails(personId: TraktId) {
        val person = personDetailsState.value
        if (person?.biography != null && (person.followable != null || !isFollowEnabled())) {
            return
        }
        try {
            personDetailsState.update {
                getPersonUseCase.getPersonDetails(personId)
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                errorState.update { error }
                Timber.recordError(error)
            }
        }
    }

    private suspend fun isFollowEnabled(): Boolean {
        return observeFollowEnabledUseCase.observeEnabled().first()
    }

    private fun loadPersonCredits(personId: TraktId) {
        creditsJob?.cancel()
        creditsJob = viewModelScope.launch {
            loadingCreditsState.update { LoadingState.Loading }
            loadCredits(personId, filterState.value)
            loadingCreditsState.update { LoadingState.Done }
        }
    }

    private suspend fun loadCredits(
        personId: TraktId,
        filter: GlobalFilter,
    ) {
        supervisorScope {
            val showCreditsAsync = async { getPersonCreditsUseCase.getShowCredits(personId, filter) }
            val movieCreditsAsync = async { getPersonCreditsUseCase.getMovieCredits(personId, filter) }

            try {
                personShowCreditsState.update { showCreditsAsync.await() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            }

            try {
                personMovieCreditsState.update { movieCreditsAsync.await() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            }
        }
    }

    fun navigateToShow(show: Show) {
        if (navigateShowState.value != null) {
            return
        }
        viewModelScope.launch {
            showLocalSource.upsertShows(listOf(show))
            navigateShowState.update { show.ids.trakt }
        }
    }

    fun navigateToMovie(movie: Movie) {
        if (navigateMovieState.value != null) {
            return
        }
        viewModelScope.launch {
            movieLocalSource.upsertMovies(listOf(movie))
            navigateMovieState.update { movie.ids.trakt }
        }
    }

    fun navigateToShow(showSlug: SlugId) {
        openMediaLink {
            val show = personShowCreditsState.value
                ?.values
                ?.firstNotNullOfOrNull { items -> items.firstOrNull { it.show.ids.slug == showSlug }?.show }
                ?: getShowDetailsUseCase.getShow(showSlug)
            navigateToShow(show)
        }
    }

    fun navigateToMovie(movieSlug: SlugId) {
        openMediaLink {
            val movie = personMovieCreditsState.value
                ?.values
                ?.firstNotNullOfOrNull { items -> items.firstOrNull { it.movie.ids.slug == movieSlug }?.movie }
                ?: getMovieDetailsUseCase.getMovie(movieSlug)
            navigateToMovie(movie)
        }
    }

    // Biography links carry only a slug, while details destinations expect Trakt IDs.
    private fun openMediaLink(resolve: suspend () -> Unit) {
        mediaLinkJob?.cancel()
        mediaLinkJob = viewModelScope.launch {
            try {
                resolve()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (error.getHttpCode() != HTTP_NOT_FOUND) {
                        Timber.recordError(error)
                    }
                }
            }
        }
    }

    fun isCurrentMediaId(targetId: TraktId): Boolean {
        return destination.sourceMediaId == targetId.value
    }

    fun clearNavigation() {
        navigateShowState.update { null }
        navigateMovieState.update { null }
    }

    fun logLink(type: PersonLinkType) {
        analytics.logLink(source = "person-summary", target = type.target)
    }

    fun logEpisodeCountReveal() {
        analytics.logSpoilerReveal(MediaType.Show.value)
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        sessionManager.observeProfile(),
        loadingDetailsState,
        loadingCreditsState,
        personDetailsState,
        personBackdropState,
        personShowCreditsState,
        personMovieCreditsState,
        collectionStateProvider.stateFlow,
        navigateShowState,
        navigateMovieState,
        errorState,
        preferredCreditsFilterState,
        filterState,
        spoilersHiddenState,
        followEnabledState,
        follow.followedIds,
        pendingFollowState,
    ) { state ->
        PersonDetailsState(
            user = state[0] as User?,
            loadingDetails = state[1] as LoadingState,
            loadingCredits = state[2] as LoadingState,
            personDetails = state[3] as Person?,
            personBackdropUrl = state[4] as String?,
            personShowCredits = state[5] as ImmutableMap<String, ImmutableList<PersonCreditItem.ShowItem>>?,
            personMovieCredits = state[6] as ImmutableMap<String, ImmutableList<PersonCreditItem.MovieItem>>?,
            collection = state[7] as UserCollectionState,
            navigateShow = state[8] as TraktId?,
            navigateMovie = state[9] as TraktId?,
            error = state[10] as Exception?,
            preferredCreditsFilter = state[11] as String?,
            filter = state[12] as GlobalFilter,
            spoilersHidden = state[13] as Boolean,
            followEnabled = state[14] as Boolean,
            followedIds = state[15] as ImmutableSet<TraktId>,
            pendingFollow = state[16] as Boolean?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
