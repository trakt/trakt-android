package tv.trakt.trakt.core.home.sections.recommended.whythis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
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
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.common.model.recommended.RecommendedPerson
import tv.trakt.trakt.common.model.recommended.RecommendedSource
import tv.trakt.trakt.core.billing.analytics.VipUpsellImpressions
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.home.sections.recommended.usecase.GetRecommendationReasonsUseCase

@Suppress("UNCHECKED_CAST")
internal class WhyThisViewModel(
    private val item: RecommendedItem,
    private val getRecommendationReasonsUseCase: GetRecommendationReasonsUseCase,
    private val sessionManager: SessionManager,
    private val upsellImpressions: VipUpsellImpressions,
) : ViewModel() {
    private val initialState = WhyThisState(sources = item.sources)

    private val sourcesState = MutableStateFlow(initialState.sources)
    private val peopleState = MutableStateFlow(initialState.people)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val userState = MutableStateFlow(initialState.user)

    init {
        observeUser()
        if (item.sources.isEmpty()) {
            loadReasons()
        }
    }

    private fun observeUser() {
        sessionManager.observeProfile()
            .onEach { user -> userState.update { user } }
            .launchIn(viewModelScope)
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
    ) { state ->
        WhyThisState(
            sources = state[0] as ImmutableList<RecommendedSource>,
            people = state[1] as ImmutableList<RecommendedPerson>,
            loading = state[2] as LoadingState,
            user = state[3] as User?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
