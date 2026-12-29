package tv.trakt.trakt.core.people.follow.followed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.observeForegroundRefresh
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.FollowedPerson
import tv.trakt.trakt.common.model.people.FollowedPersonTitle
import tv.trakt.trakt.core.people.follow.helpers.PersonFollowDelegate
import tv.trakt.trakt.core.people.follow.model.FollowedPeopleSurface
import tv.trakt.trakt.core.people.follow.model.FollowedPersonItem
import tv.trakt.trakt.core.people.follow.model.sortedByNextTitle
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowingAnyoneUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase
import tv.trakt.trakt.helpers.collapsing.CollapseDelegate
import tv.trakt.trakt.helpers.collapsing.CollapsingManager
import kotlin.time.Duration.Companion.milliseconds

private val TITLES_RELOAD_DELAY = 750.milliseconds

@OptIn(FlowPreview::class)
@Suppress("UNCHECKED_CAST")
internal class FollowedPeopleViewModel(
    private val surface: FollowedPeopleSurface,
    private val getFollowedPeopleUseCase: GetFollowedPeopleUseCase,
    private val getFollowingAnyoneUseCase: GetFollowingAnyoneUseCase,
    private val observeEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
    private val appLifecycleProvider: AppLifecycleProvider,
    private val analytics: Analytics,
    followPersonUseCase: FollowPersonUseCase,
    collapsingManager: CollapsingManager,
) : ViewModel() {
    private val initialState = FollowedPeopleState()

    private val follow = PersonFollowDelegate(
        followPersonUseCase = followPersonUseCase,
        scope = viewModelScope,
        source = "followed-people-grid",
    )
    private val collapse = CollapseDelegate(
        manager = collapsingManager,
        scope = viewModelScope,
        key = surface.collapsingKey,
    )

    private val enabledState = MutableStateFlow(initialState.enabled)
    private val followedState = MutableStateFlow<List<FollowedPerson>>(emptyList())
    private val titlesState = MutableStateFlow(initialState.titles)
    private val followedAnyoneBeforeState = MutableStateFlow(initialState.followedAnyoneBefore)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)

    private var dataJob: Job? = null

    val messages = follow.messages

    init {
        observeEnabled()
        observePeople()
        observeFollowedChanges()
        observeForeground()
    }

    private fun observeEnabled() {
        observeEnabledUseCase.observeEnabled()
            .onEach { enabled ->
                followedAnyoneBeforeState.update { getFollowingAnyoneUseCase.isFollowingAnyone() }
                enabledState.update { enabled }
                if (enabled) {
                    loadData()
                } else {
                    dataJob?.cancel()
                    followedState.update { emptyList() }
                    titlesState.update { initialState.titles }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observePeople() {
        merge(getFollowedPeopleUseCase.observePeople(), follow.pendingIds)
            .onEach { showConfirmedPeople() }
            .launchIn(viewModelScope)

        getFollowedPeopleUseCase.observePeople()
            .filterNotNull()
            .map { it.isNotEmpty() }
            .distinctUntilChanged()
            .onEach(getFollowingAnyoneUseCase::setFollowingAnyone)
            .launchIn(viewModelScope)
    }

    private fun showConfirmedPeople() {
        val people = getFollowedPeopleUseCase.observePeople().value ?: return

        followedState.update { shown ->
            val shownIds = shown.map { it.id }.toSet()
            val confirmed = people.filter { it.id in shownIds || !follow.isPending(it.id) }
            when {
                surface.keepUnfollowed -> confirmed.filterNot { it.id in shownIds } + shown
                else -> confirmed
            }
        }
    }

    private fun observeFollowedChanges() {
        if (surface.keepUnfollowed) {
            return
        }

        follow.followedIds
            .drop(1)
            .debounce(TITLES_RELOAD_DELAY)
            .onEach {
                dataJob?.join()
                if (enabledState.value) {
                    loadTitles()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeForeground() {
        appLifecycleProvider.observeForegroundRefresh()
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        if (!enabledState.value) {
            return
        }

        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            try {
                errorState.update { null }
                if (followedState.value.isEmpty()) {
                    loadingState.update { Loading }
                }
                getFollowedPeopleUseCase.loadPeople()
                loadTitles()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (followedState.value.isEmpty()) {
                        errorState.update { error }
                    }
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    private suspend fun loadTitles() {
        try {
            val titles = when {
                getFollowedPeopleUseCase.observePeople().value.isNullOrEmpty() -> initialState.titles
                else -> getFollowedPeopleUseCase.getTitles()
            }
            titlesState.update { titles }
        } catch (error: Exception) {
            error.rethrowCancellation()
            Timber.recordError(error)
        }
    }

    fun setFollowed(
        person: Person,
        followed: Boolean,
    ) {
        follow.setFollowed(person, followed)
    }

    fun logScreenView() {
        analytics.logScreenView(screenName = "cast_and_crew")
    }

    fun setCollapsed(collapsed: Boolean) {
        collapse.set(collapsed)
    }

    private val peopleState = combine(followedState, titlesState) { people, titles ->
        people.sortedByNextTitle(titles)
    }

    val state = combine(
        enabledState,
        peopleState,
        titlesState,
        follow.followedIds,
        collapse.state,
        loadingState,
        errorState,
        follow.pendingIds,
        followedAnyoneBeforeState,
    ) { state ->
        FollowedPeopleState(
            enabled = state[0] as Boolean,
            people = state[1] as ImmutableList<FollowedPersonItem>,
            titles = state[2] as ImmutableList<FollowedPersonTitle>,
            followedIds = state[3] as ImmutableSet<TraktId>,
            collapsed = state[4] as Boolean,
            loading = state[5] as LoadingState,
            error = state[6] as Exception?,
            followPendingIds = state[7] as ImmutableSet<TraktId>,
            followedAnyoneBefore = state[8] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
