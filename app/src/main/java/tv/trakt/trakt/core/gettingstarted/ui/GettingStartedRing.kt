package tv.trakt.trakt.core.gettingstarted.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.helpers.extensions.rememberAnimationsDisabled
import tv.trakt.trakt.ui.theme.TraktTheme

private const val SEGMENT_GAP_DEGREES = 20F
private const val FILL_DURATION_MS = 600
private const val PULSE_UP_DURATION_MS = 300
private const val PULSE_SCALE = 1.33F
private const val GLOW_DURATION_MS = 750
private val ringSize = 28.dp
private val ringStroke = 2.5.dp

@Composable
internal fun GettingStartedRing(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    skipped: Int = 0,
) {
    val filled = TraktTheme.colors.accent
    val skippedColor = TraktTheme.colors.textSecondary
    val empty = TraktTheme.colors.navigationContent.copy(alpha = 0.3F)
    val animationsDisabled = rememberAnimationsDisabled()

    var shownDone by rememberSaveable { mutableIntStateOf(done) }
    var fromDone by remember { mutableIntStateOf(shownDone) }
    val fill = remember { Animatable(1F) }
    val pulse = remember { Animatable(1F) }
    val glow = remember { Animatable(1F) }

    LaunchedEffect(done) {
        if (done <= shownDone || animationsDisabled) {
            fromDone = done
            shownDone = done
            return@LaunchedEffect
        }
        fill.snapTo(0F)
        fromDone = shownDone
        shownDone = done
        launch { fill.animateTo(1F, tween(FILL_DURATION_MS, easing = FastOutSlowInEasing)) }
        launch {
            glow.snapTo(0F)
            glow.animateTo(1F, tween(GLOW_DURATION_MS, easing = LinearEasing))
        }
        pulse.animateTo(PULSE_SCALE, tween(PULSE_UP_DURATION_MS))
        pulse.animateTo(
            targetValue = 1F,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(ringSize)
            .drawBehind { drawStepGlow(glow.value, filled) }
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            repeat(total) { index ->
                val segmentFill = when {
                    index < fromDone -> 1F
                    index < shownDone -> fill.value
                    else -> 0F
                }
                if (segmentFill < 1F) {
                    val base = if (index - shownDone in 0 until skipped) skippedColor else empty
                    drawSegment(index, total, base, 1F)
                }
                if (segmentFill > 0F) {
                    drawSegment(index, total, filled, segmentFill)
                }
            }
        }

        AnimatedContent(
            targetState = shownDone,
            transitionSpec = {
                (slideInVertically { it } + fadeIn()) togetherWith
                    (slideOutVertically { -it } + fadeOut())
            },
            label = "GettingStartedRingCount",
        ) { count ->
            Text(
                text = count.toString(),
                style = TraktTheme.typography.meta.copy(
                    fontSize = 12.sp,
                ),
                color = TraktTheme.colors.navigationContent,
                modifier = Modifier.padding(1.dp),
            )
        }
    }
}

private fun DrawScope.drawSegment(
    index: Int,
    total: Int,
    color: Color,
    fraction: Float,
) {
    val strokeWidth = ringStroke.toPx()
    val inset = strokeWidth / 2
    val segmentSweep = 360F / total - SEGMENT_GAP_DEGREES
    drawArc(
        color = color,
        startAngle = -90F + index * 360F / total + SEGMENT_GAP_DEGREES / 2,
        sweepAngle = segmentSweep * fraction,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokeWidth, size.height - strokeWidth),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawStepGlow(
    progress: Float,
    color: Color,
) {
    if (progress >= 1F) return
    val expansion = EaseOut.transform(progress)
    val fade = 1F - progress
    val baseRadius = size.minDimension / 2

    val glowRadius = baseRadius * lerp(0.8F, 1.9F, expansion)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.5F * fade), Color.Transparent),
            center = center,
            radius = glowRadius,
        ),
        radius = glowRadius,
    )

    drawCircle(
        color = color,
        alpha = fade,
        radius = baseRadius * lerp(1F, 1.7F, expansion),
        style = Stroke(width = lerp(3F, 0.5F, expansion) * density),
    )
}

@PreviewTraktLightDark
@Composable
private fun GettingStartedRingPreview() {
    TraktThemePreview {
        Row(
            horizontalArrangement = spacedBy(4.dp),
        ) {
            GettingStartedRing(done = 0, total = 5)
            GettingStartedRing(done = 1, total = 5)
            GettingStartedRing(done = 2, total = 5, skipped = 1)
            GettingStartedRing(done = 5, total = 5)
        }
    }
}
