package tv.trakt.trakt.core.gettingstarted

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.BuildConfig
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.model.GettingStartedOutcome
import tv.trakt.trakt.common.model.GettingStartedRecord
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.networking.helpers.ConnectivityMonitor
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepItem
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepStatus
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.Toast
import tv.trakt.trakt.core.gettingstarted.domain.GettingStartedEvaluation
import tv.trakt.trakt.core.gettingstarted.domain.GettingStartedInput
import tv.trakt.trakt.core.gettingstarted.domain.GettingStartedRecordUseCase
import tv.trakt.trakt.core.gettingstarted.domain.GettingStartedRemote
import tv.trakt.trakt.core.gettingstarted.domain.LoadGettingStartedSignalsUseCase
import tv.trakt.trakt.core.gettingstarted.domain.SyncGettingStartedUseCase
import tv.trakt.trakt.core.gettingstarted.domain.evaluateGettingStarted
import tv.trakt.trakt.core.gettingstarted.domain.isNewAccount
import tv.trakt.trakt.core.gettingstarted.domain.withSkipped
import tv.trakt.trakt.core.gettingstarted.domain.withTracked
import tv.trakt.trakt.core.gettingstarted.domain.withUnskipped
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val toastDuration = 3.seconds
private val pushDebounce = 1.seconds
private val syncRetryDelay = 30.seconds

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
internal class GettingStartedViewModel(
    private val sessionManager: SessionManager,
    private val loadSignalsUseCase: LoadGettingStartedSignalsUseCase,
    private val recordUseCase: GettingStartedRecordUseCase,
    private val syncUseCase: SyncGettingStartedUseCase,
    private val dataChanges: DataChanges,
    private val connectivityMonitor: ConnectivityMonitor,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = GettingStartedState()

    private val userIdState = MutableStateFlow<TraktId?>(null)
    private val pulledUserState = MutableStateFlow<TraktId?>(null)
    private val recordState = MutableStateFlow<GettingStartedRecord?>(null)
    private val toastState = MutableStateFlow<Toast?>(null)

    private var toastJob: Job? = null

    init {
        observeRecord()
        observeRefreshTriggers()
        observeSync()
    }

    private fun observeRecord() {
        sessionManager.observeProfile()
            .map { it?.ids?.trakt }
            .distinctUntilChangedBy { it }
            .onEach { userId -> userIdState.update { userId } }
            .flatMapLatest { userId ->
                when (userId) {
                    null -> flowOf(null)
                    else -> recordUseCase.observeRecord(userId)
                }
            }
            .onEach { record -> recordState.update { record } }
            .launchIn(viewModelScope)
    }

    private fun observeRefreshTriggers() {
        sessionManager.observeProfile()
            .distinctUntilChangedBy { it?.ids?.trakt }
            .flatMapLatest { user ->
                if (user == null) {
                    emptyFlow()
                } else {
                    merge(
                        pulledUserState.filter { it == user.ids.trakt }
                            .take(1)
                            .flatMapLatest { connectivityMonitor.observeOnline().filter { it } }
                            .map { false },
                        dataChanges.observe(Kind.Watchlist, Kind.History, Kind.CheckIn, Kind.Ratings, Kind.Social)
                            .debounce(500.milliseconds)
                            .map { true },
                    ).map { byAction -> user to byAction }
                }
            }
            .mapLatest { (user, byAction) -> refresh(user, byAction) }
            .launchIn(viewModelScope)
    }

    private fun observeSync() {
        sessionManager.observeProfile()
            .map { it?.ids?.trakt }
            .distinctUntilChangedBy { it }
            .flatMapLatest { userId ->
                when (userId) {
                    null -> emptyFlow()
                    else -> syncRecord(userId)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun syncRecord(userId: TraktId): Flow<Unit> {
        return flow {
            var remote = syncUseCase.pull(userId)
            pulledUserState.update { userId }
            while (remote is GettingStartedRemote.Unavailable) {
                awaitSyncRetry()
                remote = syncUseCase.pull(userId)
            }
            if (remote !is GettingStartedRemote.Loaded) return@flow

            var synced = remote.record
            recordUseCase.observeRecord(userId)
                .filterNotNull()
                .debounce(pushDebounce)
                .collectLatest { record ->
                    if (record == synced) return@collectLatest
                    while (!syncUseCase.push(record)) {
                        awaitSyncRetry()
                    }
                    synced = record
                }
        }
    }

    private suspend fun awaitSyncRetry() {
        delay(syncRetryDelay)
        connectivityMonitor.observeOnline().first { it }
    }

    private suspend fun refresh(
        user: User,
        byAction: Boolean,
    ) {
        try {
            val userId = user.ids.trakt
            val existing = recordUseCase.observeRecord(userId).first()
            if (existing?.outcome != null) return

            val now = nowUtcInstant()
            val joinedAt = user.joinedAt?.let { runCatching { it.toInstant() }.getOrNull() }
            val bypassEligibility = user.isDirector || BuildConfig.DEBUG
            if (!bypassEligibility && !isNewAccount(joinedAt, existing?.startedAt, now)) return

            val signals = loadSignalsUseCase.loadSignals()
            var applied: GettingStartedEvaluation? = null
            recordUseCase.updateRecord(userId) { current ->
                if (current?.outcome != null) return@updateRecord current
                evaluateGettingStarted(
                    input = GettingStartedInput(record = current, signals = signals, byAction = byAction),
                    now = now,
                ).also { applied = it }.record
            }
            val evaluation = applied ?: return

            val record = evaluation.record
            if (evaluation.started) {
                analytics.logGettingStartedStart(done = record.doneCount)
            }
            evaluation.newlyDone.forEach { (step, source) ->
                analytics.logGettingStartedStep(step = step.name.lowercase(), source = source.name.lowercase())
            }
            record.outcome?.let {
                analytics.logGettingStartedEnd(outcome = it.name.lowercase(), skipped = record.skippedCount)
            }

            if (byAction && evaluation.newlyDone.isNotEmpty() && record.outcome != GettingStartedOutcome.Retire) {
                showToast(
                    Toast(
                        done = record.doneCount,
                        total = GettingStartedStep.entries.size,
                        skipped = record.skippedCount,
                    ),
                )
            }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    private fun showToast(toast: Toast) {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            toastState.update { toast }
            delay(toastDuration)
            toastState.update { null }
        }
    }

    fun onOpen() {
        val current = state.value
        analytics.logGettingStartedOpen(done = current.doneCount, total = current.total)
    }

    fun onTrack(step: GettingStartedStep) {
        updateRecord { it.withTracked(step, nowUtcInstant()) }
    }

    fun onStopTracking() {
        updateRecord { it.withTracked(null, nowUtcInstant()) }
    }

    fun onSkip(step: GettingStartedStep) {
        updateSkipped(step, skip = true)
    }

    fun onUndoSkip(step: GettingStartedStep) {
        updateSkipped(step, skip = false)
    }

    private fun updateSkipped(
        step: GettingStartedStep,
        skip: Boolean,
    ) {
        val now = nowUtcInstant()
        val transform: (GettingStartedRecord) -> GettingStartedRecord = { record ->
            if (skip) record.withSkipped(step, now) else record.withUnskipped(step, now)
        }
        updateRecord(transform)
        analytics.logGettingStartedSkip(step = step.name.lowercase(), action = if (skip) "skip" else "undo")

        val current = recordState.value ?: return
        val next = transform(current)
        val outcome = next.outcome
        if (current.outcome == null && outcome != null) {
            analytics.logGettingStartedEnd(
                outcome = outcome.name.lowercase(),
                skipped = next.skippedCount,
            )
        }
    }

    private fun updateRecord(transform: (GettingStartedRecord) -> GettingStartedRecord) {
        val userId = userIdState.value ?: return
        viewModelScope.launch {
            recordUseCase.updateRecord(userId) { it?.let(transform) }
        }
    }

    val state = combine(
        recordState,
        toastState,
    ) { state ->
        val record = state[0] as GettingStartedRecord?
        val active = record != null && record.outcome == null
        GettingStartedState(
            visible = active,
            steps = GettingStartedStep.entries.map { step ->
                StepItem(
                    step = step,
                    status = when {
                        record == null -> StepStatus.Todo
                        record.isDone(step) -> StepStatus.Done
                        record.isSkipped(step) -> StepStatus.Skipped
                        else -> StepStatus.Todo
                    },
                )
            }.toImmutableList(),
            tracked = record?.trackedStep?.takeIf { active },
            toast = state[1] as Toast?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
