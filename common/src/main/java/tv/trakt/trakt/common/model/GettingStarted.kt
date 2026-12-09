package tv.trakt.trakt.common.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class GettingStartedStep {
    Account,
    Watchlist,
    Watched,
    Rate,
    Follow,
}

@Serializable
enum class GettingStartedSource {
    Action,
    Account,
}

@Serializable
enum class GettingStartedOutcome {
    Complete,
    Retire,
}

@Immutable
@Serializable
data class GettingStartedRecord(
    val startedAt: Long,
    val updatedAt: Long,
    val baseline: Map<GettingStartedStep, Int> = emptyMap(),
    val steps: Map<GettingStartedStep, GettingStartedSource> = emptyMap(),
    val skipped: Set<GettingStartedStep> = emptySet(),
    val outcome: GettingStartedOutcome? = null,
)
