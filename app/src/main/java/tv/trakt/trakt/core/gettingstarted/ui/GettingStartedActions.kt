package tv.trakt.trakt.core.gettingstarted.ui

import tv.trakt.trakt.common.model.GettingStartedStep

internal data class GettingStartedActions(
    val onOpen: () -> Unit = {},
    val onTrack: (GettingStartedStep) -> Unit = {},
    val onStopTracking: () -> Unit = {},
    val onSkip: (GettingStartedStep) -> Unit = {},
    val onUndoSkip: (GettingStartedStep) -> Unit = {},
)
