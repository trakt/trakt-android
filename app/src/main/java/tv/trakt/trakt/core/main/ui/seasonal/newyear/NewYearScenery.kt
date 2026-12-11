package tv.trakt.trakt.core.main.ui.seasonal.newyear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import tv.trakt.trakt.common.ui.theme.colors.Blue50
import tv.trakt.trakt.common.ui.theme.colors.Blue700
import tv.trakt.trakt.common.ui.theme.colors.Blue800
import tv.trakt.trakt.common.ui.theme.colors.Blue900
import tv.trakt.trakt.common.ui.theme.colors.Orange400
import tv.trakt.trakt.core.main.ui.seasonal.SplashEaseOutQuint
import tv.trakt.trakt.core.main.ui.seasonal.alternate
import tv.trakt.trakt.core.main.ui.seasonal.oneShot
import tv.trakt.trakt.resources.R
import kotlin.math.roundToInt

private const val SKYLINE_RATIO = 6089F / 1249F
private const val BEAM_HALF_ANGLE = 6F

private val SkyZenith = lerp(Color.Black, Blue900, 0.35F)
private val SkyHorizon = lerp(Color.Black, Blue900, 0.75F)
private val HazeBottom = lerp(Color.Black, Blue900, 0.55F)

/** The night sky behind the New Year splash: a deep blue gradient with a faint star field. */
@Composable
internal fun NewYearSky(
    clock: LongState,
    modifier: Modifier = Modifier,
) {
    val stars = ImageBitmap.imageResource(R.drawable.img_new_year_stars)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = oneShot(clock.longValue, delay = 0, duration = 900) },
    ) {
        drawRect(Brush.verticalGradient(listOf(SkyZenith, SkyHorizon)))
        drawEllipseGlow(color = Blue700.copy(alpha = 0.3F), center = Offset(0.5F, 1F), radii = Size(1.1F, 0.4F))
        drawEllipseGlow(color = Blue800.copy(alpha = 0.22F), center = Offset(0.5F, 0.36F), radii = Size(0.7F, 0.45F))
        drawEllipseGlow(color = Orange400.copy(alpha = 0.16F), center = Offset(0.5F, 1F), radii = Size(0.9F, 0.26F))
        drawStars(stars)
    }
}

private fun DrawScope.drawEllipseGlow(
    color: Color,
    center: Offset,
    radii: Size,
) {
    val radiusX = size.width * radii.width
    val radiusY = size.height * radii.height
    val pivot = Offset(size.width * center.x, size.height * center.y)
    scale(scaleX = 1F, scaleY = radiusY / radiusX, pivot = pivot) {
        drawCircle(
            brush = Brush.radialGradient(
                0F to color,
                0.75F to Color.Transparent,
                center = pivot,
                radius = radiusX,
            ),
            radius = radiusX,
            center = pivot,
        )
    }
}

private fun DrawScope.drawStars(stars: ImageBitmap) {
    val scale = maxOf(size.width / stars.width, size.height / stars.height)
    val width = (stars.width * scale).roundToInt()
    val height = (stars.height * scale).roundToInt()

    drawIntoCanvas { canvas ->
        canvas.saveLayer(
            size.toRect(),
            Paint().apply {
                blendMode = BlendMode.Screen
                alpha = 0.6F
            },
        )
        drawImage(
            image = stars,
            dstOffset = IntOffset(((size.width - width) / 2).roundToInt(), 0),
            dstSize = IntSize(width, height),
        )
        drawRect(
            brush = Brush.verticalGradient(0.55F to Color.Black, 0.9F to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
        canvas.restore()
    }
}

/** Height of the skyline band for a splash of [maxHeight]. */
internal fun skylineHeight(maxHeight: Dp): Dp {
    return (maxHeight * 0.3F).coerceIn(144.dp, 380.dp)
}

/** A city skyline repeated across the width, with two searchlights sweeping the sky. */
@Composable
internal fun NewYearSkyline(
    height: Dp,
    clock: LongState,
    modifier: Modifier = Modifier,
) {
    val skyline = ImageBitmap.imageResource(R.drawable.img_new_year_skyline)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val progress = oneShot(clock.longValue, delay = 200, duration = 900, easing = SplashEaseOutQuint)
                alpha = progress
                translationY = (1F - progress) * this.size.height * 0.3F
            },
    ) {
        Searchlight(originX = 0.18F) {
            alternate(clock.longValue, delay = 0, duration = 11_000)
        }
        Searchlight(originX = 0.82F) {
            alternate(clock.longValue + 6_000, delay = 0, duration = 13_000)?.let { 1F - it }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCity(skyline)
            drawRect(
                brush = Brush.verticalGradient(
                    0F to Color.Transparent,
                    0.55F to Blue900.copy(alpha = 0.35F),
                    1F to HazeBottom,
                    startY = size.height * 0.55F,
                    endY = size.height,
                ),
                topLeft = Offset(0F, size.height * 0.55F),
                size = Size(size.width, size.height * 0.45F),
            )
        }
    }
}

@Composable
private fun Searchlight(
    originX: Float,
    sweep: () -> Float?,
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        drawBeam(
            origin = Offset(size.width * originX, size.height * 0.7F),
            angle = sweep()?.let { lerp(-24F, 18F, it) } ?: -12F,
        )
    }
}

private fun DrawScope.drawBeam(
    origin: Offset,
    angle: Float,
) {
    val length = size.height * 1.8F
    rotate(degrees = angle, pivot = origin) {
        drawRect(
            brush = Brush.sweepGradient(
                (270F - BEAM_HALF_ANGLE) / 360F to Color.Transparent,
                (270F - 1.5F) / 360F to Blue50.copy(alpha = 0.22F),
                (270F + 1.5F) / 360F to Blue50.copy(alpha = 0.22F),
                (270F + BEAM_HALF_ANGLE) / 360F to Color.Transparent,
                center = origin,
            ),
            topLeft = Offset(origin.x - length * 0.2F, origin.y - length),
            size = Size(length * 0.4F, length),
            blendMode = BlendMode.Screen,
        )
        drawRect(
            brush = Brush.verticalGradient(
                0.1F to Color.Transparent,
                0.9F to Color.Black,
                startY = origin.y - length,
                endY = origin.y,
            ),
            topLeft = Offset(origin.x - length * 0.2F, origin.y - length),
            size = Size(length * 0.4F, length),
            blendMode = BlendMode.DstIn,
        )
    }
}

private fun DrawScope.drawCity(skyline: ImageBitmap) {
    val tileHeight = size.height
    val tileWidth = tileHeight * SKYLINE_RATIO
    val dstSize = IntSize(tileWidth.roundToInt(), tileHeight.roundToInt())
    val centerLeft = (size.width - tileWidth) / 2

    listOf(-1, 0, 1).forEach { index ->
        val left = centerLeft + index * tileWidth
        if (left > size.width || left + tileWidth < 0) return@forEach
        val mirrored = index != 0
        translate(left = left) {
            scale(scaleX = if (mirrored) -1F else 1F, scaleY = 1F, pivot = Offset(tileWidth / 2, 0F)) {
                drawImage(image = skyline, dstSize = dstSize)
            }
        }
    }
}
