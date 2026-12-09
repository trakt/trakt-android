@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.gettingstarted.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.core.gettingstarted.GettingStartedState
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepItem
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepStatus
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun GettingStartedSheet(
    state: GettingStartedState,
    visible: Boolean,
    onDismiss: () -> Unit,
    onStepClick: (GettingStartedStep) -> Unit,
    onSkip: (GettingStartedStep) -> Unit,
    onUndoSkip: (GettingStartedStep) -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
) {
    val sheetScope = rememberCoroutineScope()

    if (visible) {
        TraktBottomSheet(
            sheetState = sheetState,
            onDismiss = onDismiss,
        ) {
            GettingStartedView(
                state = state,
                onStepClick = { step ->
                    sheetScope
                        .launch { sheetState.hide() }
                        .invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                onStepClick(step)
                            }
                        }
                },
                onSkip = onSkip,
                onUndoSkip = onUndoSkip,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

@Composable
private fun GettingStartedView(
    state: GettingStartedState,
    onStepClick: (GettingStartedStep) -> Unit,
    onSkip: (GettingStartedStep) -> Unit,
    onUndoSkip: (GettingStartedStep) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
    ) {
        Column(verticalArrangement = spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(12.dp),
            ) {
                GettingStartedRing(done = state.doneCount, total = state.total)
                Text(
                    text = stringResource(R.string.getting_started_title),
                    style = TraktTheme.typography.heading5,
                    color = TraktTheme.colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.getting_started_progress, state.doneCount, state.total),
                    style = TraktTheme.typography.meta,
                    color = TraktTheme.colors.textSecondary,
                )
            }
            Text(
                text = stringResource(R.string.getting_started_subtitle),
                style = TraktTheme.typography.paragraphSmaller,
                color = TraktTheme.colors.textSecondary,
            )
        }

        state.steps.forEach { item ->
            StepRow(
                item = item,
                focused = item.step == state.firstOpenStep,
                onClick = { onStepClick(item.step) },
                onSkip = { onSkip(item.step) },
                onUndoSkip = { onUndoSkip(item.step) },
            )
        }
    }
}

@Composable
private fun StepRow(
    item: StepItem,
    focused: Boolean,
    onClick: () -> Unit,
    onSkip: () -> Unit,
    onUndoSkip: () -> Unit,
) {
    val step = item.step
    val done = item.status == StepStatus.Done
    val contentColor = if (done) TraktTheme.colors.textSecondary else TraktTheme.colors.textPrimary

    Column(verticalArrangement = spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(if (done) R.drawable.ic_check else step.icon),
                contentDescription = null,
                tint = if (done) TraktTheme.colors.accent else contentColor,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1F)) {
                Text(
                    text = stringResource(step.title),
                    style = TraktTheme.typography.cardTitle,
                    color = contentColor,
                )
                Text(
                    text = stringResource(step.hint),
                    style = TraktTheme.typography.cardSubtitle,
                    color = TraktTheme.colors.textSecondary,
                )
            }
            if (item.status == StepStatus.Skipped) {
                Text(
                    text = stringResource(R.string.getting_started_button_undo),
                    style = TraktTheme.typography.buttonTertiary,
                    color = TraktTheme.colors.accent,
                    modifier = Modifier.onClick(onClick = onUndoSkip),
                )
            }
        }

        if (item.status == StepStatus.Todo && step.cta != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(16.dp),
            ) {
                PrimaryButton(
                    text = stringResource(requireNotNull(step.cta)),
                    onClick = onClick,
                    height = 40.dp,
                    containerColor = if (focused) {
                        TraktTheme.colors.primaryButtonContainer
                    } else {
                        TraktTheme.colors.chipContainer
                    },
                )
                Text(
                    text = stringResource(R.string.getting_started_button_skip),
                    style = TraktTheme.typography.buttonTertiary,
                    color = TraktTheme.colors.textSecondary,
                    modifier = Modifier.onClick(onClick = onSkip),
                )
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun GettingStartedViewPreview() {
    TraktThemePreview {
        GettingStartedView(
            state = previewState,
            onStepClick = {},
            onSkip = {},
            onUndoSkip = {},
        )
    }
}

private val previewState = GettingStartedState(
    visible = true,
    steps = persistentListOf(
        StepItem(GettingStartedStep.Account, StepStatus.Done),
        StepItem(GettingStartedStep.Watchlist, StepStatus.Todo),
        StepItem(GettingStartedStep.Watched, StepStatus.Skipped),
        StepItem(GettingStartedStep.Rate, StepStatus.Todo),
        StepItem(GettingStartedStep.Follow, StepStatus.Todo),
    ),
)
