package tv.trakt.trakt.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withContext
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val SharePromptDuration = 8.seconds

// The ring is a timer, so it has to keep its length when system animations are off.
private object TimerDurationScale : MotionDurationScale {
    override val scaleFactor = 1F
}

/** Close button with a ring that fills up while [running], then calls [onDismiss]. */
@Composable
internal fun AutoDismissButton(
    running: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    restartKey: Any? = null,
    duration: Duration = SharePromptDuration,
) {
    val progress = remember { Animatable(0F) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(running, restartKey, duration) {
        progress.snapTo(0F)
        if (running) {
            withContext(TimerDurationScale) {
                progress.animateTo(
                    targetValue = 1F,
                    animationSpec = tween(
                        durationMillis = duration.inWholeMilliseconds.toInt(),
                        easing = LinearEasing,
                    ),
                )
            }
            currentOnDismiss()
        }
    }

    Box(
        contentAlignment = Center,
        modifier = modifier.size(24.dp),
    ) {
        CircularProgressIndicator(
            progress = { progress.value },
            modifier = Modifier.size(24.dp),
            trackColor = Color.Transparent,
            color = TraktTheme.colors.textPrimary,
            strokeWidth = 1.5.dp,
        )
        Box(
            contentAlignment = Center,
            modifier = Modifier
                .requiredSize(48.dp)
                .onClick(onClick = onDismiss),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_2),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        AutoDismissButton(
            running = false,
            onDismiss = {},
        )
    }
}
