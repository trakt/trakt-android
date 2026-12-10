package tv.trakt.trakt.core.gettingstarted.domain

import tv.trakt.trakt.common.model.GettingStartedRecord
import tv.trakt.trakt.common.model.GettingStartedSource
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.common.model.GettingStartedStep.Account
import tv.trakt.trakt.common.model.GettingStartedStep.Follow
import tv.trakt.trakt.common.model.GettingStartedStep.Rate
import tv.trakt.trakt.common.model.GettingStartedStep.Watched
import tv.trakt.trakt.common.model.GettingStartedStep.Watchlist
import tv.trakt.trakt.common.model.GettingStartedStepRecord
import tv.trakt.trakt.common.model.GettingStartedStepStatus
import tv.trakt.trakt.common.model.GettingStartedTracked
import java.time.Duration
import java.time.Instant

internal const val NEW_ACCOUNT_DAYS = 30L
internal const val ACTIVE_ITEMS = 20
internal const val INACTIVE_DAYS = 60L

internal data class GettingStartedSignals(
    val watchlist: Int = 0,
    val plays: Int = 0,
    val ratings: Int = 0,
    val following: Int = 0,
) {
    fun countOf(step: GettingStartedStep): Int {
        return when (step) {
            Account -> 0
            Watchlist -> watchlist
            Watched -> plays
            Rate -> ratings
            Follow -> following
        }
    }
}

internal data class GettingStartedEvaluation(
    val record: GettingStartedRecord,
    val started: Boolean,
    val newlyDone: Map<GettingStartedStep, GettingStartedSource>,
)

internal data class GettingStartedInput(
    val record: GettingStartedRecord?,
    val signals: GettingStartedSignals,
    val byAction: Boolean,
)

private val activeSteps = setOf(Watchlist, Watched, Rate)

internal fun isNewAccount(
    joinedAt: Instant?,
    startedAt: Long?,
    now: Instant,
): Boolean {
    if (joinedAt == null) return false
    val reference = startedAt?.let(Instant::ofEpochMilli) ?: now
    return Duration.between(joinedAt, reference) < Duration.ofDays(NEW_ACCOUNT_DAYS)
}

internal fun evaluateGettingStarted(
    input: GettingStartedInput,
    now: Instant,
): GettingStartedEvaluation {
    val nowMillis = now.toEpochMilli()
    val signals = input.signals
    val started = input.record == null
    val current = input.record ?: GettingStartedRecord(
        startedAt = nowMillis,
        steps = mapOf(Account.id to doneStep(nowMillis, GettingStartedSource.Account)),
    )
    if (current.outcome != null) {
        return GettingStartedEvaluation(current, started, emptyMap())
    }

    val source = if (input.byAction && !started) GettingStartedSource.Action else GettingStartedSource.Account
    val newlyDone = GettingStartedStep.entries
        .filter { !current.isDone(it) && signals.countOf(it) >= 1 }
        .associateWith { source }

    val progressed = current.copy(
        steps = current.steps + newlyDone.map { (step, source) -> step.id to doneStep(nowMillis, source) },
        tracked = when (current.trackedStep) {
            in newlyDone -> GettingStartedTracked(stepId = null, at = nowMillis)
            else -> current.tracked
        },
    )
    val record = when {
        progressed.isResolved -> progressed.copy(completedAt = nowMillis)
        isRetired(progressed, signals, now) -> progressed.copy(retiredAt = nowMillis)
        else -> progressed
    }

    return GettingStartedEvaluation(
        record = record,
        started = started,
        newlyDone = newlyDone,
    )
}

internal fun GettingStartedRecord.withSkipped(
    step: GettingStartedStep,
    now: Instant,
): GettingStartedRecord {
    if (isDone(step) || isSkipped(step)) return this
    val skipped = withStep(step, GettingStartedStepRecord(GettingStartedStepStatus.Skipped, now.toEpochMilli()))
        .let { if (it.trackedStep == step) it.withTracked(null, now) else it }
    return if (skipped.isResolved) skipped.copy(completedAt = now.toEpochMilli()) else skipped
}

private val GettingStartedRecord.isResolved: Boolean
    get() = GettingStartedStep.entries.all { isDone(it) || isSkipped(it) }

internal fun GettingStartedRecord.withUnskipped(
    step: GettingStartedStep,
    now: Instant,
): GettingStartedRecord {
    if (!isSkipped(step)) return this
    return withStep(step, GettingStartedStepRecord(GettingStartedStepStatus.Todo, now.toEpochMilli()))
        .copy(completedAt = null)
}

internal fun GettingStartedRecord.withTracked(
    step: GettingStartedStep?,
    now: Instant,
): GettingStartedRecord {
    if (tracked?.stepId == step?.id) return this
    return copy(tracked = GettingStartedTracked(stepId = step?.id, at = now.toEpochMilli()))
}

internal fun mergeGettingStarted(
    local: GettingStartedRecord?,
    remote: GettingStartedRecord?,
): GettingStartedRecord? {
    if (local == null) return remote
    if (remote == null) return local

    val steps = (local.steps.keys + remote.steps.keys).associateWith { id ->
        mergeStep(local.steps[id], remote.steps[id])
    }.filterValuesNotNull()

    return GettingStartedRecord(
        startedAt = minOf(local.startedAt, remote.startedAt),
        completedAt = when {
            steps.values.any { it.status == GettingStartedStepStatus.Todo } -> null
            else -> earliest(local.completedAt, remote.completedAt)
        },
        retiredAt = earliest(local.retiredAt, remote.retiredAt),
        tracked = newerTracked(local.tracked, remote.tracked)?.let { tracked ->
            val status = tracked.stepId?.let { steps[it]?.status }
            if (status == null || status == GettingStartedStepStatus.Todo) tracked else tracked.copy(stepId = null)
        },
        steps = steps,
    )
}

private fun mergeStep(
    local: GettingStartedStepRecord?,
    remote: GettingStartedStepRecord?,
): GettingStartedStepRecord? {
    if (local == null) return remote
    if (remote == null) return local
    val localDone = local.status == GettingStartedStepStatus.Done
    val remoteDone = remote.status == GettingStartedStepStatus.Done
    return when {
        localDone && !remoteDone -> local
        remoteDone && !localDone -> remote
        local.at > remote.at -> local
        else -> remote
    }
}

private fun newerTracked(
    local: GettingStartedTracked?,
    remote: GettingStartedTracked?,
): GettingStartedTracked? {
    if (local == null) return remote
    if (remote == null) return local
    return if (local.at > remote.at) local else remote
}

private fun earliest(
    local: Long?,
    remote: Long?,
): Long? = listOfNotNull(local, remote).minOrNull()

private fun <K, V : Any> Map<K, V?>.filterValuesNotNull(): Map<K, V> {
    return mapNotNull { (key, value) -> value?.let { key to it } }.toMap()
}

private fun GettingStartedRecord.withStep(
    step: GettingStartedStep,
    record: GettingStartedStepRecord,
): GettingStartedRecord = copy(steps = steps + (step.id to record))

private fun doneStep(
    at: Long,
    source: GettingStartedSource,
) = GettingStartedStepRecord(status = GettingStartedStepStatus.Done, at = at, source = source)

private fun isRetired(
    record: GettingStartedRecord,
    signals: GettingStartedSignals,
    now: Instant,
): Boolean {
    val alreadyActive = activeSteps.any {
        signals.countOf(it) >= ACTIVE_ITEMS && record.stepOf(it)?.source != GettingStartedSource.Action
    }
    val idle = Duration.between(Instant.ofEpochMilli(record.lastActivityAt), now) >= Duration.ofDays(INACTIVE_DAYS)
    return alreadyActive || idle
}
