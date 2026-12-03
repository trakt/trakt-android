package tv.trakt.trakt.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.ui.theme.colors.Purple400
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.ui.theme.TraktTheme

private const val RING_VIEWPORT = 40F
private const val RING_RADIUS = 16F
private const val RING_STROKE = 4F

@Composable
internal fun ProgressRing(
    progress: Float?,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val trackColor = TraktTheme.colors.textSecondary.copy(alpha = 0.25F)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val scale = this.size.minDimension / RING_VIEWPORT
            val radius = RING_RADIUS * scale

            drawCircle(
                color = trackColor,
                radius = radius,
                style = Stroke(width = RING_STROKE * scale),
            )

            if (progress != null && progress > 0F) {
                drawArc(
                    color = color,
                    startAngle = -90F,
                    sweepAngle = 360F * progress.coerceAtMost(1F),
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = RING_STROKE * scale, cap = StrokeCap.Round),
                )
            }
        }

        content()
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Row(
            horizontalArrangement = spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            ProgressRing(progress = 0.4F, color = Purple400, size = 44.dp)
            ProgressRing(progress = 1F, color = Purple400, size = 56.dp) {
                Text(
                    text = "1/1",
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.meta,
                )
            }
        }
    }
}
