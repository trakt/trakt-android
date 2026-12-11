package tv.trakt.trakt.core.main.ui.seasonal

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

/** Trakt mark in a 60 unit box: a ring broken at the top right and four strokes. */
internal object SplashTraktMark {
    const val BOX = 60F
    const val PADDING = 4F

    val Center = Offset(30F, 30F)
    const val RING_RADIUS = 27.5F
    const val RING_START_ANGLE = 19F
    const val RING_SWEEP = 264F

    val LongStroke = Offset(29.92F, 34.75F) to Offset(53.89F, 6.17F)
    val ShortStroke = Offset(16.93F, 27.11F) to Offset(35.82F, 42.96F)
    val BackStroke = Offset(56.69F, 18.31F) to Offset(42.49F, 35.24F)
    val TickStroke = Offset(26.88F, 22.41F) to Offset(23.36F, 19.45F)

    val Strokes = listOf(LongStroke, ShortStroke, BackStroke, TickStroke)

    fun ringPath(progress: Float = 1F): Path {
        return Path().apply {
            arcTo(
                rect = Rect(center = Center, radius = RING_RADIUS),
                startAngleDegrees = RING_START_ANGLE,
                sweepAngleDegrees = RING_SWEEP * progress,
                forceMoveTo = true,
            )
        }
    }

    fun strokesPath(): Path {
        return Path().apply {
            Strokes.forEach { (start, end) ->
                moveTo(start.x, start.y)
                lineTo(end.x, end.y)
            }
        }
    }
}

/** Runs [block] in mark units, fitting the padded mark box into [size] at [topLeft]. */
internal fun DrawScope.withinTraktMark(
    topLeft: Offset,
    size: Size,
    block: DrawScope.() -> Unit,
) {
    val box = SplashTraktMark.BOX + SplashTraktMark.PADDING * 2
    val unit = size.minDimension / box
    translate(topLeft.x + SplashTraktMark.PADDING * unit, topLeft.y + SplashTraktMark.PADDING * unit) {
        scale(scale = unit, pivot = Offset.Zero) {
            block()
        }
    }
}

internal fun markStroke(width: Float): Stroke {
    return Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

internal fun DrawScope.drawMarkLine(
    line: Pair<Offset, Offset>,
    brush: Brush,
    width: Float,
) {
    drawLine(
        brush = brush,
        start = line.first,
        end = line.second,
        strokeWidth = width,
        cap = StrokeCap.Round,
    )
}

internal fun lerpLine(
    from: Pair<Offset, Offset>,
    to: Pair<Offset, Offset>,
    fraction: Float,
): Pair<Offset, Offset> {
    return lerp(from.first, to.first, fraction) to lerp(from.second, to.second, fraction)
}
