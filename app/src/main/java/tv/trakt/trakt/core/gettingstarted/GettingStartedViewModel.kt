package tv.trakt.trakt.core.gettingstarted

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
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
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepItem
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepStatus
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.Toast
import tv.trakt.trakt.core.gettingstarted.domain.GettingStartedRecordUseCase
import tv.trakt.trakt.core.gettingstarted.domain.LoadGettingStartedSignalsUseCase
import tv.trakt.trakt.core.gettingstarted.domain.evaluateGettingStarted
import tv.trakt.trakt.core.gettingstarted.domain.isNewAccount
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val toastDuration = 3.seconds

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
internal class GettingStartedViewModel(
    private val sessionManager: SessionManager,
    private val loadSignalsUseCase: LoadGettingStartedSignalsUseCase,
    private val recordUseCase: GettingStartedRecordUseCase,
    private val dataChanges: DataChanges,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = GettingStartedState()

    private val userIdState = MutableStateFlow<TraktId?>(null)
    private val recordState = MutableStateFlow<GettingStartedRecord?>(null)
    private val trackedState = MutableStateFlow<GettingStartedStep?>(null)
    private val toastState = MutableStateFlow<Toast?>(null)

    private var toastJob: Job? = null

    init {
        observeRecord()
        observeRefreshTriggers()
    }

    private fun observeRecord() {
        sessionManager.observeProfile()
            .map { it?.ids?.trakt }
            .distinctUntilChangedBy { it }
            .onEach {
                userIdState.update { _ -> it }
                trackedState.update { null }
            }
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
                        flowOf(false),
                        dataChanges.observe(Kind.Watchlist, Kind.History, Kind.Ratings, Kind.Social)
                            .debounce(500.milliseconds)
                            .map { true },
                    ).map { byAction -> user to byAction }
                }
            }
            .mapLatest { (user, byAction) -> refresh(user, byAction) }
            .launchIn(viewModelScope)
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
            if (!isNewAccount(joinedAt, existing?.startedAt, now)) return

            val evaluation = evaluateGettingStarted(
                record = existing,
                signals = loadSignalsUseCase.loadSignals(),
                byAction = byAction,
                now = now,
            )
            recordUseCase.updateRecord(userId) { evaluation.record }

            val record = evaluation.record
            if (evaluation.started) {
                analytics.logGettingStartedStart(done = record.steps.size)
            }
            evaluation.newlyDone.forEach { (step, source) ->
                analytics.logGettingStartedStep(step = step.name.lowercase(), source = source.name.lowercase())
            }
            record.outcome?.let {
                analytics.logGettingStartedEnd(outcome = it.name.lowercase(), skipped = record.skipped.size)
            }

            if (evaluation.newlyDone.isNotEmpty()) {
                trackedState.update { tracked -> tracked.takeUnless { it in evaluation.newlyDone } }
            }
            if (byAction && evaluation.newlyDone.isNotEmpty() && record.outcome != GettingStartedOutcome.Retire) {
                showToast(Toast(done = record.steps.size, total = GettingStartedStep.entries.size))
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
        trackedState.update { step }
    }

    fun onStopTracking() {
        trackedState.update { null }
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
        val userId = userIdState.value ?: return
        viewModelScope.launch {
            recordUseCase.updateRecord(userId) { record ->
                record?.copy(skipped = if (skip) record.skipped + step else record.skipped - step)
            }
            analytics.logGettingStartedSkip(step = step.name.lowercase(), action = if (skip) "skip" else "undo")
        }
    }

    val state = combine(
        recordState,
        trackedState,
        toastState,
    ) { state ->
        val record = state[0] as GettingStartedRecord?
        GettingStartedState(
            visible = record != null && record.outcome == null,
            steps = GettingStartedStep.entries.map { step ->
                StepItem(
                    step = step,
                    status = when {
                        record == null -> StepStatus.Todo
                        step in record.steps -> StepStatus.Done
                        step in record.skipped -> StepStatus.Skipped
                        else -> StepStatus.Todo
                    },
                )
            }.toImmutableList(),
            tracked = state[1] as GettingStartedStep?,
            toast = state[2] as Toast?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
