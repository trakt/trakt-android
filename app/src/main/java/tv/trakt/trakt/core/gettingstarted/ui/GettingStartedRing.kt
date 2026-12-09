package tv.trakt.trakt.core.gettingstarted.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.ui.theme.TraktTheme

private const val SEGMENT_GAP_DEGREES = 22F
private val ringSize = 28.dp
private val ringStroke = 2.5.dp

@Composable
internal fun GettingStartedRing(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val filled = TraktTheme.colors.accent
    val empty = TraktTheme.colors.navigationContent.copy(alpha = 0.3F)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(ringSize),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = ringStroke.toPx()
            val inset = strokeWidth / 2
            val segmentSweep = 360F / total - SEGMENT_GAP_DEGREES
            repeat(total) { index ->
                drawArc(
                    color = if (index < done) filled else empty,
                    startAngle = -90F + index * 360F / total + SEGMENT_GAP_DEGREES / 2,
                    sweepAngle = segmentSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }

        Text(
            text = done.toString(),
            style = TraktTheme.typography.meta,
            color = TraktTheme.colors.navigationContent,
            modifier = Modifier.padding(1.dp),
        )
    }
}
