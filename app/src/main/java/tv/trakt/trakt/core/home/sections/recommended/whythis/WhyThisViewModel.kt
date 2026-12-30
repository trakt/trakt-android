package tv.trakt.trakt.core.home.sections.recommended.whythis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.common.model.recommended.RecommendedPerson
import tv.trakt.trakt.common.model.recommended.RecommendedSource
import tv.trakt.trakt.core.billing.analytics.VipUpsellImpressions
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.home.sections.recommended.usecase.GetRecommendationReasonsUseCase
import tv.trakt.trakt.core.people.follow.helpers.PersonFollowDelegate
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase

@Suppress("UNCHECKED_CAST")
internal class WhyThisViewModel(
    private val item: RecommendedItem,
    private val getRecommendationReasonsUseCase: GetRecommendationReasonsUseCase,
    private val sessionManager: SessionManager,
    private val upsellImpressions: VipUpsellImpressions,
    private val observeFollowEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
    private val getFollowedPeopleUseCase: GetFollowedPeopleUseCase,
    followPersonUseCase: FollowPersonUseCase,
) : ViewModel() {
    private val initialState = WhyThisState(sources = item.sources)

    private val follow = PersonFollowDelegate(
        followPersonUseCase = followPersonUseCase,
        scope = viewModelScope,
        source = "recommendation-reasons",
    )

    private val sourcesState = MutableStateFlow(initialState.sources)
    private val peopleState = MutableStateFlow(initialState.people)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val userState = MutableStateFlow(initialState.user)
    private val followEnabledState = MutableStateFlow(initialState.followEnabled)

    val followMessages = follow.messages

    init {
        observeUser()
        observeFollowEnabled()
        if (item.sources.isEmpty()) {
            loadReasons()
        }
    }

    private fun observeUser() {
        sessionManager.observeProfile()
            .onEach { user -> userState.update { user } }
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

    fun setFollowed(
        person: Person,
        followed: Boolean,
    ) {
        follow.setFollowed(person, followed)
    }

    private fun loadReasons() {
        viewModelScope.launch {
            try {
                loadingState.update { Loading }

                val reasons = getRecommendationReasonsUseCase.getReasons(
                    type = item.type,
                    mediaId = item.id,
                )

                sourcesState.update {
                    reasons.sources.orEmpty()
                        .map(RecommendedSource::fromDto)
                        .toImmutableList()
                }
                peopleState.update {
                    reasons.people.orEmpty()
                        .map(RecommendedPerson::fromDto)
                        .toImmutableList()
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    fun logUpsellSeen() {
        upsellImpressions.log(VipUpsellSource.RecommendationReasons)
    }

    val state = combine(
        sourcesState,
        peopleState,
        loadingState,
        userState,
        followEnabledState,
        follow.followedIds,
        follow.pendingIds,
    ) { state ->
        WhyThisState(
            sources = state[0] as ImmutableList<RecommendedSource>,
            people = state[1] as ImmutableList<RecommendedPerson>,
            loading = state[2] as LoadingState,
            user = state[3] as User?,
            followEnabled = state[4] as Boolean,
            followedIds = state[5] as ImmutableSet<TraktId>,
            followPendingIds = state[6] as ImmutableSet<TraktId>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
