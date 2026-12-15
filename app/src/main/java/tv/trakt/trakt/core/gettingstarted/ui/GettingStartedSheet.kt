@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.gettingstarted.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.core.gettingstarted.GettingStartedState
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepItem
import tv.trakt.trakt.core.gettingstarted.GettingStartedState.StepStatus
import tv.trakt.trakt.core.settings.ui.SettingsSegmentedGroup
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.TraktTheme

private val progressBarHeight = 6.dp
private val stepIconBox = 28.dp

private fun stepIconSize(
    @DrawableRes icon: Int,
): Dp {
    return when (icon) {
        R.drawable.ic_check -> 22.dp
        R.drawable.ic_star_trakt_on, R.drawable.ic_following -> 24.dp
        else -> 28.dp
    }
}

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
        verticalArrangement = spacedBy(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState(), overscrollEffect = null)
            .padding(bottom = 24.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_trakt_icon),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(30.dp),
            )
            TraktHeader(
                title = stringResource(R.string.button_label_onboarding),
                subtitle = stringResource(R.string.onboarding_set_first_steps_title),
            )
        }

        GettingStartedProgressHeader(
            done = state.doneCount,
            total = state.total,
            skipped = state.skippedCount,
        )

        var expandedStep by remember(state.firstOpenStep) { mutableStateOf(state.firstOpenStep) }

        SettingsSegmentedGroup(
            containerColor = TraktTheme.colors.dialogOnContainer,
            itemPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
            modifier = Modifier
                .padding(top = 6.dp),
        ) {
            state.steps.forEach { item ->
                item {
                    StepRow(
                        item = item,
                        expanded = item.step == expandedStep,
                        onExpand = { expandedStep = item.step },
                        onClick = { onStepClick(item.step) },
                        onSkip = { onSkip(item.step) },
                        onUndoSkip = { onUndoSkip(item.step) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GettingStartedProgressHeader(
    done: Int,
    total: Int,
    skipped: Int,
) {
    Column(verticalArrangement = spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = spacedBy(32.dp),
        ) {
            Column(
                verticalArrangement = spacedBy(4.dp),
                modifier = Modifier.weight(1F),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_set_first_steps_subtitle),
                    style = TraktTheme.typography.paragraphSmaller,
                    color = TraktTheme.colors.textPrimary,
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = done.toString(),
                    style = TraktTheme.typography.heading4,
                    color = TraktTheme.colors.textPrimary,
                )
                Text(
                    text = " / $total",
                    style = TraktTheme.typography.meta,
                    color = TraktTheme.colors.textSecondary,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }

        Row(
            horizontalArrangement = spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(progressBarHeight),
        ) {
            repeat(total) { index ->
                Box(
                    modifier = Modifier
                        .weight(1F)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100))
                        .background(
                            when {
                                index < done -> TraktTheme.colors.accent
                                index < done + skipped -> TraktTheme.colors.textSecondary
                                else -> TraktTheme.colors.chipContainer
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun StepRow(
    item: StepItem,
    expanded: Boolean,
    onExpand: () -> Unit,
    onClick: () -> Unit,
    onSkip: () -> Unit,
    onUndoSkip: () -> Unit,
) {
    val step = item.step
    val done = item.status == StepStatus.Done
    val skipped = item.status == StepStatus.Skipped
    val contentColor = if (done || skipped) TraktTheme.colors.textSecondary else TraktTheme.colors.textPrimary

    val iconRes = if (done) R.drawable.ic_check else step.icon
    val expandable = item.status == StepStatus.Todo && step.cta != null

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(14.dp),
        modifier = Modifier.onClick(enabled = expandable && !expanded, onClick = onExpand),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(stepIconBox),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (done) TraktTheme.colors.textSecondary else contentColor,
                modifier = Modifier.size(stepIconSize(iconRes)),
            )
        }

        Column(
            verticalArrangement = spacedBy(10.dp),
            modifier = Modifier.weight(1F),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(12.dp),
            ) {
                Column(
                    verticalArrangement = spacedBy(1.dp),
                    modifier = Modifier.weight(1F),
                ) {
                    Text(
                        text = stringResource(step.title),
                        style = TraktTheme.typography.paragraph
                            .copy(fontWeight = FontWeight.W500),
                        color = contentColor,
                        maxLines = 1,
                        overflow = Ellipsis,
                    )
                    step.hint?.takeIf { !done }?.let {
                        Text(
                            text = stringResource(if (skipped) R.string.onboarding_status_skipped else it),
                            style = TraktTheme.typography.paragraphSmaller,
                            color = TraktTheme.colors.textSecondary,
                            maxLines = 2,
                            overflow = Ellipsis,
                        )
                    }
                }
                if (expandable && !expanded) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cheveron_down),
                        contentDescription = null,
                        tint = TraktTheme.colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (item.status == StepStatus.Skipped) {
                    Text(
                        text = stringResource(R.string.button_text_onboarding_undo),
                        style = TraktTheme.typography.buttonTertiary,
                        color = TraktTheme.colors.textSecondary,
                        modifier = Modifier.onClick(onClick = onUndoSkip),
                    )
                }
            }

            if (expandable && expanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PrimaryButton(
                        text = step.cta?.let { stringResource(it) }.orEmpty(),
                        onClick = onClick,
                        height = 36.dp,
                    )
                    Text(
                        text = stringResource(R.string.button_text_onboarding_skip),
                        style = TraktTheme.typography.buttonTertiary,
                        color = TraktTheme.colors.textSecondary,
                        modifier = Modifier.onClick(onClick = onSkip),
                    )
                }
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

@PreviewTraktLightDark
@Composable
private fun GettingStartedViewFollowPreview() {
    TraktThemePreview {
        GettingStartedView(
            state = previewState.copy(
                steps = persistentListOf(
                    StepItem(GettingStartedStep.Account, StepStatus.Done),
                    StepItem(GettingStartedStep.Watchlist, StepStatus.Done),
                    StepItem(GettingStartedStep.Watched, StepStatus.Done),
                    StepItem(GettingStartedStep.Rate, StepStatus.Skipped),
                    StepItem(GettingStartedStep.Follow, StepStatus.Todo),
                ),
            ),
            onStepClick = {},
            onSkip = {},
            onUndoSkip = {},
        )
    }
}
