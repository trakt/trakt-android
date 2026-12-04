package tv.trakt.trakt.core.summary.lore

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
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.core.featureflags.model.FeatureFlag
import tv.trakt.trakt.core.featureflags.usecases.FeatureFlagsUseCase
import tv.trakt.trakt.core.summary.lore.model.LoreMenuMedia
import tv.trakt.trakt.core.summary.lore.model.LoreTab
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.core.summary.lore.usecases.GetLoreMenuMediaUseCase
import tv.trakt.trakt.core.summary.lore.usecases.GetLoreWatchedUseCase
import tv.trakt.trakt.core.summary.lore.usecases.GetMediaLoreUseCase
import tv.trakt.trakt.core.summary.recap.usecases.GetSeasonRecapUseCase
import kotlin.time.Duration.Companion.milliseconds

@Suppress("UNCHECKED_CAST")
internal class MediaLoreViewModel(
    private val mediaType: MediaType,
    private val mediaId: TraktId,
    private val getLoreUseCase: GetMediaLoreUseCase,
    private val getWatchedUseCase: GetLoreWatchedUseCase,
    private val getMenuMediaUseCase: GetLoreMenuMediaUseCase,
    private val getRecapUseCase: GetSeasonRecapUseCase,
    private val collectionStateProvider: CollectionStateProvider,
    private val featureFlagsUseCase: FeatureFlagsUseCase,
    private val sessionManager: SessionManager,
    private val dataChanges: DataChanges,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = MediaLoreState(mediaType = mediaType)

    private val enabledState = MutableStateFlow(initialState.enabled)
    private val loreState = MutableStateFlow(initialState.lore)
    private val userState = MutableStateFlow(initialState.user)
    private val watchedState = MutableStateFlow(initialState.watched)
    private val caughtUpState = MutableStateFlow(initialState.caughtUp)
    private val tabState = MutableStateFlow(initialState.tab)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val menuState = MutableStateFlow(initialState.menu)

    private var loadJob: Job? = null
    private var watchedJob: Job? = null
    private var menuJob: Job? = null

    init {
        observeEnabled()
        observeVip()
        observeHistory()
        collectionStateProvider.launchIn(viewModelScope)
    }

    private fun observeEnabled() {
        featureFlagsUseCase.observeEnabled(FeatureFlag.MovieLore)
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
            .onEach {
                loreState.value?.let { loadWatched(it) }
            }
            .launchIn(viewModelScope)
    }

    private fun loadData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                loadingState.update { Loading }

                val user = sessionManager.getProfile()
                userState.update { user }

                val lore = getLoreUseCase.getLore(
                    type = mediaType,
                    id = mediaId,
                    isVip = user?.isAnyVip == true,
                )
                loreState.update { lore }

                if (lore != null) {
                    loadWatched(lore)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    loreState.update { null }
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    private fun loadWatched(lore: MediaLore) {
        watchedJob?.cancel()

        if (userState.value == null) {
            watchedState.update { LoreWatched.None }
            return
        }

        watchedJob = viewModelScope.launch {
            try {
                watchedState.update {
                    getWatchedUseCase.getWatched(shows = lore.shows)
                }

                if (mediaType == MediaType.Show) {
                    caughtUpState.update {
                        getRecapUseCase.getCaughtUp(mediaId) != null
                    }
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    watchedState.update { LoreWatched.None }
                    caughtUpState.update { it ?: false }
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun clearData() {
        loadJob?.cancel()
        watchedJob?.cancel()
        loreState.update { null }
        watchedState.update { null }
        caughtUpState.update { null }
    }

    fun onOpen() {
        analytics.logLoreOpen(mediaType.value)
    }

    fun selectTab(tab: LoreTab) {
        if (tabState.value == tab) return
        tabState.update { tab }
        analytics.logLoreTab(
            mediaType = mediaType.value,
            tab = tab.value,
        )
    }

    fun onReveal() {
        analytics.logLoreReveal(mediaType.value)
    }

    fun onUpsellSeen() {
        analytics.vip.logUpsellImpression(initialState.upsellSource.value)
    }

    fun openMenu(title: LoreTitle) {
        if (menuJob?.isActive == true) return
        menuJob = viewModelScope.launch {
            try {
                val media = getMenuMediaUseCase.getMedia(title)
                menuState.update { media }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun closeMenu() {
        menuState.update { null }
    }

    val state = combine(
        enabledState,
        loreState,
        userState,
        watchedState,
        caughtUpState,
        tabState,
        loadingState,
        menuState,
        collectionStateProvider.stateFlow,
    ) { state ->
        MediaLoreState(
            mediaType = mediaType,
            enabled = state[0] as Boolean,
            lore = state[1] as MediaLore?,
            user = state[2] as User?,
            watched = state[3] as LoreWatched?,
            caughtUp = state[4] as Boolean?,
            tab = state[5] as LoreTab,
            loading = state[6] as LoadingState,
            menu = state[7] as LoreMenuMedia?,
            collection = state[8] as UserCollectionState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
