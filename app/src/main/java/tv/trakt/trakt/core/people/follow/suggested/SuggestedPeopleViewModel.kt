package tv.trakt.trakt.core.people.follow.suggested

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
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
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.lifecycle.AppLifecycleProvider
import tv.trakt.trakt.common.helpers.lifecycle.observeForegroundRefresh
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.SuggestedPeople
import tv.trakt.trakt.core.people.follow.helpers.PersonFollowDelegate
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage
import tv.trakt.trakt.core.people.follow.model.SuggestedPeopleSource
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetSuggestedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase
import tv.trakt.trakt.helpers.collapsing.CollapseDelegate
import tv.trakt.trakt.helpers.collapsing.CollapsingManager
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
@Suppress("UNCHECKED_CAST")
internal class SuggestedPeopleViewModel(
    private val source: SuggestedPeopleSource,
    private val getSuggestedPeopleUseCase: GetSuggestedPeopleUseCase,
    private val getFollowedPeopleUseCase: GetFollowedPeopleUseCase,
    private val observeEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
    private val appLifecycleProvider: AppLifecycleProvider,
    private val dataChanges: DataChanges,
    followPersonUseCase: FollowPersonUseCase,
    collapsingManager: CollapsingManager,
) : ViewModel() {
    private val initialState = SuggestedPeopleState()
    private val origin = ChangeOrigin.unique()

    private val follow = PersonFollowDelegate(
        followPersonUseCase = followPersonUseCase,
        scope = viewModelScope,
        source = source.analyticsName,
    )
    private val collapse = CollapseDelegate(
        manager = collapsingManager,
        scope = viewModelScope,
        key = source.collapsingKey,
    )

    private val enabledState = MutableStateFlow(initialState.enabled)
    private val suggestedState = MutableStateFlow(initialState.suggested)
    private val hiddenIdsState = MutableStateFlow(initialState.hiddenIds)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)

    private var dataJob: Job? = null
    private var isTouched = false
    private val latestHides = mutableMapOf<TraktId, Any>()
    private val confirmedHides = mutableMapOf<TraktId, Boolean>()

    val messages = follow.messages

    init {
        observeEnabled()
        observeForeground()
        observeHiddenElsewhere()
    }

    private fun observeEnabled() {
        observeEnabledUseCase.observeEnabled()
            .onEach { enabled ->
                enabledState.update { enabled }
                if (enabled) {
                    loadData()
                } else {
                    dataJob?.cancel()
                    suggestedState.update { null }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeForeground() {
        appLifecycleProvider.observeForegroundRefresh()
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    private fun observeHiddenElsewhere() {
        dataChanges.observe(Kind.SuggestedPeople, exclude = origin)
            .debounce(200.milliseconds)
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    /**
     * Followed and hidden people keep their card until the user comes back to the screen.
     */
    fun onScreenShown() {
        if (isTouched) {
            loadData()
        }
    }

    private fun loadData() {
        if (!enabledState.value) {
            return
        }

        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            try {
                isTouched = false
                errorState.update { null }
                if (suggestedState.value == null) {
                    loadingState.update { Loading }
                }

                getFollowedPeopleUseCase.loadPeopleIfMissing()
                val suggested = getSuggestedPeopleUseCase.getPeople()

                if (!isTouched) {
                    suggestedState.update { suggested }
                    hiddenIdsState.update { initialState.hiddenIds }
                }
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

    fun setFollowed(
        person: Person,
        followed: Boolean,
    ) {
        isTouched = true
        follow.setFollowed(person, followed)
    }

    /**
     * A failed change goes back to the last state the server confirmed, unless a later tap replaced it.
     */
    fun setHidden(
        person: Person,
        hidden: Boolean,
    ) {
        val id = person.ids.trakt
        val change = Any()
        latestHides[id] = change
        if (id !in confirmedHides) {
            confirmedHides[id] = id in hiddenIdsState.value
        }
        isTouched = true
        showAsHidden(id, hidden)

        viewModelScope.launch {
            try {
                getSuggestedPeopleUseCase.setHidden(
                    personId = id,
                    hidden = hidden,
                    source = source.analyticsName,
                    origin = origin,
                )
                confirmedHides[id] = hidden
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
                if (latestHides[id] !== change) {
                    return@launch
                }
                showAsHidden(id, confirmedHides.getValue(id))
                follow.show(
                    when {
                        hidden -> FollowPersonMessage.HideFailed(person.name)
                        else -> FollowPersonMessage.FollowFailed(person.name)
                    },
                )
            } finally {
                if (latestHides[id] === change) {
                    latestHides.remove(id)
                    confirmedHides.remove(id)
                }
            }
        }
    }

    private fun showAsHidden(
        id: TraktId,
        hidden: Boolean,
    ) {
        hiddenIdsState.update { ids ->
            when {
                hidden -> ids + id
                else -> ids - id
            }.toImmutableSet()
        }
    }

    fun setCollapsed(collapsed: Boolean) {
        collapse.set(collapsed)
    }

    val state = combine(
        enabledState,
        suggestedState,
        follow.followedIds,
        hiddenIdsState,
        collapse.state,
        loadingState,
        errorState,
        follow.pendingIds,
    ) { state ->
        SuggestedPeopleState(
            enabled = state[0] as Boolean,
            suggested = state[1] as SuggestedPeople?,
            followedIds = state[2] as ImmutableSet<TraktId>,
            hiddenIds = state[3] as ImmutableSet<TraktId>,
            collapsed = state[4] as Boolean,
            loading = state[5] as LoadingState,
            error = state[6] as Exception?,
            followPendingIds = state[7] as ImmutableSet<TraktId>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
