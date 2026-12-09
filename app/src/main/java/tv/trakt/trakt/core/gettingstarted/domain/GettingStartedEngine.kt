package tv.trakt.trakt.core.gettingstarted.domain

import tv.trakt.trakt.common.model.GettingStartedOutcome
import tv.trakt.trakt.common.model.GettingStartedRecord
import tv.trakt.trakt.common.model.GettingStartedSource
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.common.model.GettingStartedStep.Account
import tv.trakt.trakt.common.model.GettingStartedStep.Follow
import tv.trakt.trakt.common.model.GettingStartedStep.Rate
import tv.trakt.trakt.common.model.GettingStartedStep.Watched
import tv.trakt.trakt.common.model.GettingStartedStep.Watchlist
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
    record: GettingStartedRecord?,
    signals: GettingStartedSignals,
    byAction: Boolean,
    now: Instant,
): GettingStartedEvaluation {
    val nowMillis = now.toEpochMilli()
    val started = record == null
    val current = record ?: GettingStartedRecord(
        startedAt = nowMillis,
        updatedAt = nowMillis,
        baseline = GettingStartedStep.entries.associateWith(signals::countOf),
        steps = mapOf(Account to GettingStartedSource.Account),
    )
    if (current.outcome != null) {
        return GettingStartedEvaluation(current, started, emptyMap())
    }

    val source = if (byAction) GettingStartedSource.Action else GettingStartedSource.Account
    val newlyDone = GettingStartedStep.entries
        .filter { it !in current.steps && landed(current, signals, it) }
        .associateWith { source }

    val steps = current.steps + newlyDone
    val outcome = when {
        steps.size == GettingStartedStep.entries.size -> GettingStartedOutcome.Complete
        isRetired(current, steps, signals, now) -> GettingStartedOutcome.Retire
        else -> null
    }

    return GettingStartedEvaluation(
        record = current.copy(
            steps = steps,
            skipped = current.skipped - steps.keys,
            updatedAt = if (newlyDone.isEmpty()) current.updatedAt else nowMillis,
            outcome = outcome,
        ),
        started = started,
        newlyDone = newlyDone,
    )
}

private fun landed(
    record: GettingStartedRecord,
    signals: GettingStartedSignals,
    step: GettingStartedStep,
): Boolean {
    return signals.countOf(step) - (record.baseline[step] ?: 0) >= 1
}

private fun isRetired(
    record: GettingStartedRecord,
    steps: Map<GettingStartedStep, GettingStartedSource>,
    signals: GettingStartedSignals,
    now: Instant,
): Boolean {
    val alreadyActive = activeSteps.any {
        signals.countOf(it) >= ACTIVE_ITEMS && steps[it] != GettingStartedSource.Action
    }
    val idle = Duration.between(Instant.ofEpochMilli(record.updatedAt), now) >= Duration.ofDays(INACTIVE_DAYS)
    return alreadyActive || idle
}
