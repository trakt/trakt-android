package tv.trakt.trakt.core.gettingstarted

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.model.GettingStartedStep

@Immutable
internal data class GettingStartedState(
    val visible: Boolean = false,
    val steps: ImmutableList<StepItem> = persistentListOf(),
    val tracked: GettingStartedStep? = null,
    val toast: Toast? = null,
) {
    val doneCount: Int
        get() = steps.count { it.status == StepStatus.Done }

    val skippedCount: Int
        get() = steps.count { it.status == StepStatus.Skipped }

    val total: Int
        get() = steps.size

    val firstOpenStep: GettingStartedStep?
        get() = steps.firstOrNull { it.status == StepStatus.Todo }?.step

    @Immutable
    data class StepItem(
        val step: GettingStartedStep,
        val status: StepStatus,
    )

    @Immutable
    data class Toast(
        val done: Int,
        val total: Int,
        val skipped: Int = 0,
    ) {
        val isComplete: Boolean
            get() = done == total
    }

    enum class StepStatus {
        Done,
        Skipped,
        Todo,
    }
}
