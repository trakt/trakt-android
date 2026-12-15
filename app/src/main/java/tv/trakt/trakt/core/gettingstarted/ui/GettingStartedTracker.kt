package tv.trakt.trakt.core.gettingstarted.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.core.gettingstarted.GettingStartedState
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val containerShape = RoundedCornerShape(100)

@Composable
internal fun ColumnScope.GettingStartedTracker(
    state: GettingStartedState,
    onStopTracking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toast = state.toast
    val tracked = state.tracked

    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        if (toast != null) {
            GettingStartedToast(toast = toast)
        }
    }

    AnimatedVisibility(
        visible = tracked != null && toast == null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        if (tracked != null) {
            TrackerContent(
                step = tracked,
                done = state.doneCount,
                total = state.total,
                skipped = state.skippedCount,
                onStopTracking = onStopTracking,
            )
        }
    }
}

@Composable
private fun GettingStartedToast(toast: GettingStartedState.Toast) {
    val text = when {
        toast.isComplete -> stringResource(R.string.onboarding_toast_done)
        else -> stringResource(R.string.onboarding_toast_title, toast.done, toast.total)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowSmall, containerShape, clip = false)
            .background(TraktTheme.colors.navigationContainer, containerShape)
            .pointerInput(Unit) {}
            .padding(horizontal = 13.dp, vertical = 12.dp),
    ) {
        GettingStartedRing(done = toast.done, total = toast.total, skipped = toast.skipped)
        Text(
            text = text,
            style = TraktTheme.typography.cardTitle,
            color = TraktTheme.colors.textPrimary,
        )
    }
}

@Composable
private fun TrackerContent(
    step: GettingStartedStep,
    done: Int,
    total: Int,
    skipped: Int,
    onStopTracking: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowSmall, containerShape, clip = false)
            .background(TraktTheme.colors.navigationContainer, containerShape)
            .pointerInput(Unit) {}
            .padding(
                start = 13.dp,
                end = 8.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
    ) {
        GettingStartedRing(done = done, total = total, skipped = skipped)
        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.weight(1F),
        ) {
            Text(
                text = stringResource(R.string.onboarding_progress_count, done, total),
                style = TraktTheme.typography.meta,
                color = TraktTheme.colors.textSecondary,
            )
            step.objective?.let {
                Text(
                    text = stringResource(it),
                    style = TraktTheme.typography.paragraphSmaller,
                    color = TraktTheme.colors.textPrimary,
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_close),
            contentDescription = null,
            tint = TraktTheme.colors.textSecondary,
            modifier = Modifier
                .onClick(onClick = onStopTracking)
                .padding(10.dp)
                .size(18.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun TrackerPreview() {
    TraktThemePreview {
        Column(verticalArrangement = spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            TrackerContent(step = GettingStartedStep.Rate, done = 2, total = 5, skipped = 1, onStopTracking = {})
            GettingStartedToast(toast = GettingStartedState.Toast(done = 3, total = 5, skipped = 1))
        }
    }
}
