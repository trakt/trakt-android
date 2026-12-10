package tv.trakt.trakt.common.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
enum class GettingStartedStep {
    Account,
    Watchlist,
    Watched,
    Rate,
    Follow,
    ;

    val id: String
        get() = name.lowercase()
}

@Serializable
enum class GettingStartedSource {
    @SerialName("action")
    Action,

    @SerialName("account")
    Account,
}

@Serializable
enum class GettingStartedStepStatus {
    @SerialName("done")
    Done,

    @SerialName("skipped")
    Skipped,

    @SerialName("todo")
    Todo,
}

enum class GettingStartedOutcome {
    Complete,
    Retire,
}

@Immutable
@Serializable
data class GettingStartedStepRecord(
    val status: GettingStartedStepStatus,
    val at: Long,
    val source: GettingStartedSource? = null,
)

@Immutable
@Serializable
data class GettingStartedTracked(
    val stepId: String? = null,
    val at: Long,
)

@Immutable
@Serializable
data class GettingStartedRecord(
    val startedAt: Long,
    val completedAt: Long? = null,
    val retiredAt: Long? = null,
    val tracked: GettingStartedTracked? = null,
    val steps: Map<String, GettingStartedStepRecord> = emptyMap(),
) {
    val outcome: GettingStartedOutcome?
        get() = when {
            completedAt != null -> GettingStartedOutcome.Complete
            retiredAt != null -> GettingStartedOutcome.Retire
            else -> null
        }

    val trackedStep: GettingStartedStep?
        get() = GettingStartedStep.entries.find { it.id == tracked?.stepId }

    val doneCount: Int
        get() = GettingStartedStep.entries.count(::isDone)

    val skippedCount: Int
        get() = GettingStartedStep.entries.count(::isSkipped)

    val lastActivityAt: Long
        get() = maxOf(
            startedAt,
            tracked?.at ?: 0,
            steps.values.maxOfOrNull { it.at } ?: 0,
        )

    fun stepOf(step: GettingStartedStep): GettingStartedStepRecord? = steps[step.id]

    fun isDone(step: GettingStartedStep): Boolean = stepOf(step)?.status == GettingStartedStepStatus.Done

    fun isSkipped(step: GettingStartedStep): Boolean = stepOf(step)?.status == GettingStartedStepStatus.Skipped

    fun toDto(): JsonElement = json.encodeToJsonElement(serializer(), this)

    companion object {
        const val CLIENT_STATE_KEY = "onboarding"
        const val CLIENT_STATE_SET_ID = "first-steps"

        // Web rejects a set without `steps`, so defaults are encoded; nulls stay omitted.
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }

        fun fromDto(dto: JsonElement): GettingStartedRecord? {
            return runCatching { json.decodeFromJsonElement(serializer(), dto) }.getOrNull()
        }
    }
}
