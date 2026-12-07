package tv.trakt.trakt.ui.components.mediacards

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val HighlightRingWidth = 1.5.dp
private val HighlightRingGap = 2.5.dp

internal fun Modifier.highlightRing(
    color: Color,
    corner: Dp,
): Modifier =
    drawBehind {
        val stroke = HighlightRingWidth.toPx()
        val inset = HighlightRingGap.toPx() + stroke / 2
        val radius = corner.toPx() + inset

        drawRoundRect(
            color = color,
            topLeft = Offset(-inset, -inset),
            size = Size(size.width + inset * 2, size.height + inset * 2),
            cornerRadius = CornerRadius(radius),
            style = Stroke(width = stroke),
        )
    }
