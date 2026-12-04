package tv.trakt.trakt.core.summary.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.common.model.recap.ShowRecapStory
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.featureflags.model.FeatureFlag
import tv.trakt.trakt.core.featureflags.usecases.FeatureFlagsUseCase
import tv.trakt.trakt.core.summary.recap.model.CaughtUp
import tv.trakt.trakt.core.summary.recap.model.RecapTab
import tv.trakt.trakt.core.summary.recap.usecases.GetSeasonRecapUseCase
import kotlin.time.Duration.Companion.milliseconds

@Suppress("UNCHECKED_CAST")
internal class SeasonRecapViewModel(
    private val showId: TraktId,
    private val getRecapUseCase: GetSeasonRecapUseCase,
    private val featureFlagsUseCase: FeatureFlagsUseCase,
    private val sessionManager: SessionManager,
    private val dataChanges: DataChanges,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = SeasonRecapState()

    private val enabledState = MutableStateFlow(initialState.enabled)
    private val userState = MutableStateFlow(initialState.user)
    private val caughtUpState = MutableStateFlow(initialState.caughtUp)
    private val recapState = MutableStateFlow(initialState.recap)
    private val storyState = MutableStateFlow(initialState.story)
    private val tabState = MutableStateFlow(initialState.tab)
    private val loadingState = MutableStateFlow(initialState.loading)

    private var loadJob: Job? = null

    init {
        observeEnabled()
        observeVip()
        observeHistory()
    }

    private fun observeEnabled() {
        featureFlagsUseCase.observeEnabled(FeatureFlag.SeasonRecap)
            .distinctUntilChanged()
            .onEach { enabled ->
                enabledState.update { enabled }
                if (enabled) loadData() else clearData()
            }
            .launchIn(viewModelScope)
    }

    @OptIn(FlowPreview::class)
    private fun observeVip() {
        sessionManager.observeProfile()
            .map { it?.isAnyVip }
            .distinctUntilChanged()
            .drop(1)
            .debounce(200.milliseconds)
            .filter { enabledState.value && userState.value?.isAnyVip != it }
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    @OptIn(FlowPreview::class)
    private fun observeHistory() {
        dataChanges.observe(Kind.History, Kind.Progress)
            .debounce(200.milliseconds)
            .filter { enabledState.value }
            .onEach { loadData() }
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                loadingState.update { Loading }

                val user = sessionManager.getProfile()
                userState.update { user }
                if (user == null) {
                    clearRecap()
                    return@launch
                }

                val cached = getRecapUseCase.hasCachedSeasons(showId)
                val caughtUp = getRecapUseCase.getCaughtUp(showId)
                loadRecap(user, caughtUp)
                loadingState.update { Done }

                if (cached) {
                    refreshSeasons(user, caughtUp)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    clearRecap()
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    private suspend fun loadRecap(
        user: User,
        caughtUp: CaughtUp?,
    ) {
        caughtUpState.update { caughtUp }
        if (caughtUp == null) {
            clearRecap()
            return
        }

        val recap = getRecapUseCase.getRecap(showId, caughtUp.season, user.isAnyVip)
        recapState.update { recap }

        val story = when {
            user.isAnyVip && recap?.hasStory == true -> loadStory(caughtUp.season, user.isAnyVip)
            else -> null
        }
        storyState.update { story }
    }

    private suspend fun refreshSeasons(
        user: User,
        current: CaughtUp?,
    ) {
        try {
            val fresh = getRecapUseCase.getCaughtUp(showId, refresh = true)
            if (fresh != current) {
                loadRecap(user, fresh)
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    private suspend fun loadStory(
        season: Int,
        isVip: Boolean,
    ): ShowRecapStory? {
        return try {
            getRecapUseCase.getStory(showId, season, isVip)
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            null
        }
    }

    private fun clearRecap() {
        caughtUpState.update { null }
        recapState.update { null }
        storyState.update { null }
    }

    private fun clearData() {
        loadJob?.cancel()
        clearRecap()
    }

    fun onOpen() {
        analytics.logRecapOpen()
    }

    fun selectTab(tab: RecapTab) {
        if (tabState.value == tab) return
        tabState.update { tab }
        analytics.logRecapTab(tab.value)
    }

    fun onChapterOpen() {
        analytics.logRecapChapter()
    }

    fun onUpsellSeen() {
        analytics.vip.logUpsellImpression(VipUpsellSource.SeasonRecap.value)
    }

    val state = combine(
        enabledState,
        userState,
        caughtUpState,
        recapState,
        storyState,
        tabState,
        loadingState,
    ) { state ->
        SeasonRecapState(
            enabled = state[0] as Boolean,
            user = state[1] as User?,
            caughtUp = state[2] as CaughtUp?,
            recap = state[3] as SeasonRecap?,
            story = state[4] as ShowRecapStory?,
            tab = state[5] as RecapTab,
            loading = state[6] as LoadingState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
