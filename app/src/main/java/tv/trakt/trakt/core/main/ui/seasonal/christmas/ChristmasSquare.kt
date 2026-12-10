package tv.trakt.trakt.core.main.ui.seasonal.christmas

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.ui.theme.colors.Blue100
import tv.trakt.trakt.common.ui.theme.colors.Blue900
import tv.trakt.trakt.common.ui.theme.colors.Orange300
import tv.trakt.trakt.common.ui.theme.colors.Shade10
import tv.trakt.trakt.common.ui.theme.colors.Shade940
import tv.trakt.trakt.core.main.ui.seasonal.Gold100
import tv.trakt.trakt.core.main.ui.seasonal.Gold200
import tv.trakt.trakt.core.main.ui.seasonal.Gold300
import tv.trakt.trakt.core.main.ui.seasonal.Gold50
import tv.trakt.trakt.core.main.ui.seasonal.SplashEaseOut
import tv.trakt.trakt.core.main.ui.seasonal.SplashEaseOutQuint
import tv.trakt.trakt.core.main.ui.seasonal.SplashKeyframes
import tv.trakt.trakt.core.main.ui.seasonal.SplashTraktMark
import tv.trakt.trakt.core.main.ui.seasonal.alternate
import tv.trakt.trakt.core.main.ui.seasonal.loop
import tv.trakt.trakt.core.main.ui.seasonal.markStroke
import tv.trakt.trakt.core.main.ui.seasonal.oneShot
import tv.trakt.trakt.core.main.ui.seasonal.withinTraktMark
import tv.trakt.trakt.resources.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val SCENE_RATIO = 3168F / 1344F
private const val TREE_TIP_Y = 0.261F
private const val FRONT_HEIGHT = 0.78F
private const val SQRT_HALF = 0.7071F

private val ChristmasSkyBrush = Brush.verticalGradient(
    0F to lerp(Color.Black, Blue900, 0.35F),
    0.45F to lerp(Color.Black, Blue900, 0.8F),
    1F to Blue900,
)

/** Where the scene sits so the tree tip lands below the greeting and the scene covers the screen. */
internal data class ChristmasSceneLayout(
    val sceneWidth: Dp,
    val sceneHeight: Dp,
    val sceneLeft: Dp,
    val sceneTop: Dp,
    val starSize: Dp,
    val starRoom: Dp,
    val starFall: Dp,
) {
    companion object {
        fun of(
            width: Dp,
            height: Dp,
            greetingTop: Dp,
        ): ChristmasSceneLayout {
            val starRoom = minOf(height * 0.102F, 104.dp, width * 0.13F)
            val copyRoom = greetingTop + 160.dp + starRoom
            val treeY = minOf(copyRoom + 24.dp, height * 0.58F)
            val coverHeight = width / SCENE_RATIO
            val sceneHeight = maxOf((height - treeY) / (1F - TREE_TIP_Y), coverHeight)
            val sceneWidth = sceneHeight * SCENE_RATIO

            return ChristmasSceneLayout(
                sceneWidth = sceneWidth,
                sceneHeight = sceneHeight,
                sceneLeft = (width - sceneWidth) / 2,
                sceneTop = maxOf(height - sceneHeight, treeY - sceneHeight * TREE_TIP_Y),
                starSize = minOf(sceneHeight * 0.11F, 112.dp, height * 0.11F),
                starRoom = starRoom,
                starFall = height * 0.8F,
            )
        }
    }
}

private data class Candle(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val durationMillis: Int,
    val delayMillis: Int,
)

private data class Twinkle(
    val x: Float,
    val y: Float,
    val delayMillis: Int,
    val durationMillis: Int,
    val size: Float,
)

private val Twinkles = persistentListOf(
    Twinkle(x = 50.6F, y = 33.5F, delayMillis = 200, durationMillis = 2_400, size = 1F),
    Twinkle(x = 48.8F, y = 42F, delayMillis = 1_100, durationMillis = 3_100, size = 0.8F),
    Twinkle(x = 51.9F, y = 50F, delayMillis = 600, durationMillis = 2_700, size = 1.1F),
    Twinkle(x = 47.6F, y = 60F, delayMillis = 1_700, durationMillis = 2_200, size = 0.9F),
    Twinkle(x = 53.1F, y = 66F, delayMillis = 900, durationMillis = 3_400, size = 1F),
    Twinkle(x = 49.4F, y = 75F, delayMillis = 2_200, durationMillis = 2_600, size = 1.2F),
    Twinkle(x = 33F, y = 56F, delayMillis = 1_400, durationMillis = 2_900, size = 0.8F),
    Twinkle(x = 64F, y = 57F, delayMillis = 400, durationMillis = 2_500, size = 0.8F),
    Twinkle(x = 70F, y = 70F, delayMillis = 1_900, durationMillis = 3_200, size = 1F),
)

private val Candles = persistentListOf(
    Candle(x = 10.4F, y = 68.8F, width = 0.85F, height = 2.5F, durationMillis = 3_300, delayMillis = 800),
    Candle(x = 16F, y = 69.8F, width = 0.7F, height = 2.8F, durationMillis = 2_600, delayMillis = 1_900),
    Candle(x = 16.8F, y = 79.9F, width = 0.75F, height = 3.8F, durationMillis = 3_900, delayMillis = 500),
    Candle(x = 21.3F, y = 68.8F, width = 0.8F, height = 2.6F, durationMillis = 2_700, delayMillis = 2_300),
    Candle(x = 24.4F, y = 80.5F, width = 1.6F, height = 5.5F, durationMillis = 3_500, delayMillis = 100),
    Candle(x = 27F, y = 69.8F, width = 0.8F, height = 2.8F, durationMillis = 2_400, delayMillis = 1_000),
    Candle(x = 31.9F, y = 75.7F, width = 1F, height = 1.8F, durationMillis = 3_000, delayMillis = 1_700),
    Candle(x = 15.1F, y = 96.4F, width = 1.1F, height = 3.9F, durationMillis = 3_100, delayMillis = 1_400),
    Candle(x = 82.7F, y = 81.3F, width = 1.4F, height = 5.3F, durationMillis = 3_600, delayMillis = 1_500),
    Candle(x = 84F, y = 58.4F, width = 0.7F, height = 2.8F, durationMillis = 2_500, delayMillis = 200),
    Candle(x = 85.6F, y = 56.7F, width = 0.7F, height = 3.9F, durationMillis = 3_200, delayMillis = 2_000),
    Candle(x = 94.7F, y = 58F, width = 1.5F, height = 2.7F, durationMillis = 4_100, delayMillis = 900),
    Candle(x = 98.4F, y = 52.3F, width = 0.6F, height = 4.2F, durationMillis = 2_900, delayMillis = 1_600),
    Candle(x = 86.4F, y = 96.1F, width = 1.4F, height = 3.4F, durationMillis = 3_300, delayMillis = 600),
    Candle(x = 92.7F, y = 98.1F, width = 1.3F, height = 3.7F, durationMillis = 2_800, delayMillis = 1_200),
)

private val TreeLightsOn = SplashKeyframes(
    0F to 1F,
    0.12F to 0.55F,
    0.2F to 0.9F,
    0.34F to 0.3F,
    0.44F to 0.6F,
    1F to 0F,
    easing = SplashEaseOut,
)
private val CandleOpacity = SplashKeyframes(
    0F to 0.55F,
    0.09F to 0.8F,
    0.17F to 0.45F,
    0.26F to 0.75F,
    0.41F to 0.6F,
    0.48F to 0.9F,
    0.57F to 0.5F,
    0.71F to 0.7F,
    0.83F to 0.4F,
    0.91F to 0.85F,
    1F to 0.55F,
)
private val CandleScale = SplashKeyframes(
    0F to 1F,
    0.17F to 0.96F,
    0.41F to 1.03F,
    0.57F to 0.97F,
    0.83F to 1.02F,
    1F to 1F,
)
private val TwinkleCurve = SplashKeyframes(0F to 0F, 0.5F to 1F, 1F to 0F)
private val TrailOpacity = SplashKeyframes(0F to 1F, 0.62F to 1F, 0.76F to 0F, 1F to 0F)
private val TrailScale = SplashKeyframes(0F to 1F, 0.62F to 1F, 0.76F to 0.15F, 1F to 0.15F)
private val BloomOpacity = SplashKeyframes(0F to 0F, 0.25F to 1F, 1F to 1F, easing = SplashEaseOut)
private val BloomScale = SplashKeyframes(0F to 0.6F, 0.25F to 1.3F, 1F to 1F, easing = SplashEaseOut)
private val CoreShimmer = SplashKeyframes(0F to 1F, 0.3F to 0.85F, 0.55F to 0.95F, 0.8F to 0.8F, 1F to 1F)
private val StarFallIn = CubicBezierEasing(0.45F, 0F, 0.85F, 0.55F)
private val StarFallSettle = CubicBezierEasing(0.2F, 0.8F, 0.4F, 1F)
private val StarFallBounce = CubicBezierEasing(0.5F, 0F, 0.6F, 1F)

@Composable
internal fun ChristmasSquare(
    layout: ChristmasSceneLayout,
    animate: Boolean,
    clock: LongState,
    modifier: Modifier = Modifier,
) {
    val treeDark = ImageBitmap.imageResource(R.drawable.img_christmas_tree_dark)
    val sleigh = ImageBitmap.imageResource(R.drawable.img_christmas_sleigh)
    val flight = remember { SleighFlight() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ChristmasSkyBrush),
    ) {
        Box(
            modifier = Modifier
                .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                .offset(x = layout.sceneLeft, y = layout.sceneTop)
                .requiredSize(width = layout.sceneWidth, height = layout.sceneHeight)
                .graphicsLayer {
                    val rise = oneShot(clock.longValue, delay = 0, duration = 1_400, easing = SplashEaseOutQuint)
                    alpha = rise
                    translationY = (1F - rise) * size.height * 0.04F
                },
        ) {
            Image(
                painter = painterResource(R.drawable.img_christmas_square),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(0F to Color.Transparent, 0.22F to Color.Black),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val elapsed = clock.longValue
                drawTreeDark(treeDark, elapsed)
                drawSceneGlow(elapsed)
                drawCandles(elapsed)
                if (animate) {
                    drawTwinkles(elapsed)
                    flight.draw(
                        scope = this,
                        sprite = sleigh,
                        laneY = size.height * TREE_TIP_Y - layout.starRoom.toPx() * 0.55F,
                        elapsed = elapsed,
                    )
                }
                drawStar(
                    star = StarSize(size = layout.starSize.toPx(), fall = layout.starFall.toPx()),
                    elapsed = elapsed,
                )
            }

            Image(
                painter = painterResource(R.drawable.img_christmas_square_front),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(FRONT_HEIGHT)
                    .align(Alignment.TopStart),
            )
        }
    }
}

private fun DrawScope.drawTreeDark(
    image: ImageBitmap,
    elapsed: Long,
) {
    val alpha = TreeLightsOn.at(oneShot(elapsed, delay = 1_850, duration = 1_600))
    if (alpha <= 0F) return

    drawImage(
        image = image,
        dstOffset = IntOffset((size.width * 0.3898F).toInt(), (size.height * 0.2195F).toInt()),
        dstSize = IntSize((size.width * 0.22F).toInt(), (size.height * 0.7202F).toInt()),
        alpha = alpha,
    )
}

private fun DrawScope.drawSceneGlow(elapsed: Long) {
    val breathe = alternate(elapsed, delay = 1_400, duration = 5_000) ?: 0F
    drawSoftEllipse(
        center = Offset(size.width * 0.5F, size.height * 0.58F),
        radii = Size(size.width * 0.53F, size.height * 0.5F) * SQRT_HALF,
        stops = arrayOf(0F to Orange300.copy(alpha = 0.35F), 0.65F to Color.Transparent),
        alpha = 0.55F + 0.45F * breathe,
    )
}

private fun DrawScope.drawCandles(elapsed: Long) {
    Candles.forEach { candle ->
        val progress = loop(elapsed, delay = candle.delayMillis, duration = candle.durationMillis)
        val scale = progress?.let(CandleScale::at) ?: 1F
        drawSoftEllipse(
            center = Offset(size.width * candle.x / 100F, size.height * candle.y / 100F),
            radii = Size(
                width = size.width * candle.width * 2.6F / 200F,
                height = size.height * candle.height * 1.8F / 200F,
            ) * scale,
            stops = arrayOf(
                0F to Gold100.copy(alpha = 0.7F),
                0.45F to Orange300.copy(alpha = 0.45F),
                1F to Color.Transparent,
            ),
            alpha = progress?.let(CandleOpacity::at) ?: 0.6F,
        )
    }
}

private fun DrawScope.drawTwinkles(elapsed: Long) {
    Twinkles.forEach { twinkle ->
        val progress = loop(elapsed, delay = 3_000 + twinkle.delayMillis, duration = twinkle.durationMillis)
            ?: return@forEach
        val strength = TwinkleCurve.at(progress)
        if (strength <= 0F) return@forEach

        val box = size.height * 0.04F * twinkle.size * (0.4F + 0.6F * strength)
        val center = Offset(size.width * twinkle.x / 100F, size.height * twinkle.y / 100F)
        val arm = box * 0.35F
        val armBrush = Brush.radialGradient(
            0F to Gold50,
            1F to Color.Transparent,
            center = center,
            radius = arm,
        )

        drawCircle(
            brush = Brush.radialGradient(
                0F to Shade10,
                0.12F to Gold200.copy(alpha = 0.8F),
                0.4F to Color.Transparent,
                center = center,
                radius = box * SQRT_HALF,
            ),
            radius = box * SQRT_HALF,
            center = center,
            alpha = strength,
            blendMode = BlendMode.Screen,
        )
        drawLine(
            armBrush,
            center.copy(x = center.x - arm),
            center.copy(x = center.x + arm),
            box * 0.06F,
            alpha = strength,
        )
        drawLine(
            armBrush,
            center.copy(y = center.y - arm),
            center.copy(y = center.y + arm),
            box * 0.06F,
            alpha = strength,
        )
    }
}

private data class StarSize(
    val size: Float,
    val fall: Float,
)

private fun DrawScope.drawStar(
    star: StarSize,
    elapsed: Long,
) {
    val starSize = star.size
    val centerX = size.width * 0.5015F
    drawStarSpill(
        bounds = Rect(
            left = centerX - size.width * 0.0305F,
            top = size.height * 0.224F - 0.27F * starSize,
            right = centerX + size.width * 0.0305F,
            bottom = size.height * 0.414F - 0.27F * starSize,
        ),
        elapsed = elapsed,
    )

    val boxTop = size.height * 0.269F - 0.27F * starSize - 0.66F * starSize
    val fall = starFallOffset(elapsed = elapsed, star = star)
    val box = Rect(
        offset = Offset(centerX - starSize / 2, boxTop + fall),
        size = Size(starSize, starSize),
    )

    drawStarTrail(box = box, elapsed = elapsed)
    drawStarBloom(box = box, elapsed = elapsed)
    drawStarMark(box = box)
}

private fun starFallOffset(
    elapsed: Long,
    star: StarSize,
): Float {
    val progress = oneShot(elapsed, delay = 600, duration = 1_800)
    val bounce = -0.04F * star.size
    return when {
        progress < 0.7F -> -star.fall * (1F - StarFallIn.transform(progress / 0.7F))
        progress < 0.82F -> bounce * StarFallSettle.transform((progress - 0.7F) / 0.12F)
        else -> bounce * (1F - StarFallBounce.transform((progress - 0.82F) / 0.18F))
    }
}

private fun DrawScope.drawStarSpill(
    bounds: Rect,
    elapsed: Long,
) {
    val intro = oneShot(elapsed, delay = 1_850, duration = 1_200, easing = SplashEaseOut)
    if (intro <= 0F) return
    val pulse = alternate(elapsed, delay = 3_200, duration = 2_600)?.let { 1F - 0.25F * it } ?: 1F

    drawMasked(
        bounds = bounds,
        mask = Brush.verticalGradient(
            0F to Color.Transparent,
            0.22F to Color.Black,
            startY = bounds.top,
            endY = bounds.bottom,
        ),
    ) {
        drawSoftEllipse(
            center = Offset(bounds.center.x, bounds.top + bounds.height * 0.24F),
            radii = Size(bounds.width / 2, bounds.height / 2),
            stops = arrayOf(
                0F to Gold100.copy(alpha = 0.5F),
                0.45F to Orange300.copy(alpha = 0.22F),
                1F to Color.Transparent,
            ),
            alpha = intro * pulse,
        )
    }
}

private fun DrawScope.drawStarTrail(
    box: Rect,
    elapsed: Long,
) {
    if (elapsed < 600) return
    val progress = oneShot(elapsed, delay = 600, duration = 1_800)
    val alpha = TrailOpacity.at(progress)
    if (alpha <= 0F) return

    val height = box.height * 6F * TrailScale.at(progress)
    val width = box.width * 0.22F
    val trail = Rect(
        left = box.center.x - width / 2,
        top = box.center.y - height,
        right = box.center.x + width / 2,
        bottom = box.center.y,
    )

    drawMasked(
        bounds = trail,
        mask = Brush.horizontalGradient(
            0F to Color.Transparent,
            0.4F to Color.Black,
            0.6F to Color.Black,
            1F to Color.Transparent,
            startX = trail.left,
            endX = trail.right,
        ),
    ) {
        drawRect(
            brush = Brush.verticalGradient(
                0F to Color.Transparent,
                0.45F to Gold300.copy(alpha = 0.25F),
                0.88F to Gold100.copy(alpha = 0.8F),
                1F to Shade10,
                startY = trail.top,
                endY = trail.bottom,
            ),
            topLeft = trail.topLeft,
            size = trail.size,
            alpha = alpha,
        )
    }
}

private fun DrawScope.drawStarBloom(
    box: Rect,
    elapsed: Long,
) {
    val intro = oneShot(elapsed, delay = 1_850, duration = 1_400)
    val breathe = alternate(elapsed, delay = 3_250, duration = 2_600)?.let { 1F - 0.2F * it } ?: 1F
    val bloomAlpha = BloomOpacity.at(intro) * breathe

    if (bloomAlpha > 0F) {
        val radius = box.width * 4F * SQRT_HALF * BloomScale.at(intro)
        drawCircle(
            brush = Brush.radialGradient(
                0F to Gold100.copy(alpha = 0.55F),
                0.14F to Gold300.copy(alpha = 0.28F),
                0.34F to Orange300.copy(alpha = 0.14F),
                0.62F to Color.Transparent,
                center = box.center,
                radius = radius,
            ),
            radius = radius,
            center = box.center,
            alpha = bloomAlpha,
            blendMode = BlendMode.Screen,
        )
    }

    val shimmer = loop(elapsed, delay = 3_200, duration = 4_200)?.let(CoreShimmer::at) ?: 1F
    val coreRadius = box.width * 1.4F * SQRT_HALF
    drawCircle(
        brush = Brush.radialGradient(
            0F to Gold100.copy(alpha = 0.22F),
            0.3F to Gold100.copy(alpha = 0.16F),
            0.55F to Gold300.copy(alpha = 0.08F),
            0.72F to Color.Transparent,
            center = box.center,
            radius = coreRadius,
        ),
        radius = coreRadius,
        center = box.center,
        alpha = shimmer,
        blendMode = BlendMode.Screen,
    )

    drawOval(
        brush = Brush.verticalGradient(
            0F to Gold50,
            0.35F to Gold100.copy(alpha = 0.7F),
            0.7F to Orange300.copy(alpha = 0.25F),
            1F to Color.Transparent,
            startY = box.top + box.height * 0.7F,
            endY = box.top + box.height * 0.93F,
        ),
        topLeft = Offset(box.center.x - box.width * 0.03F, box.top + box.height * 0.7F),
        size = Size(box.width * 0.06F, box.height * 0.23F),
        blendMode = BlendMode.Screen,
    )
}

private fun DrawScope.drawStarMark(box: Rect) {
    val markSize = box.width * 0.62F
    val ring = SplashTraktMark.ringPath()
    val strokes = SplashTraktMark.strokesPath()
    val light = Brush.linearGradient(
        0F to Shade10,
        1F to Gold100,
        start = Offset.Zero,
        end = Offset(SplashTraktMark.BOX * 0.45F, SplashTraktMark.BOX),
    )

    withinTraktMark(
        topLeft = Offset(box.center.x - markSize / 2, box.center.y - markSize / 2),
        size = Size(markSize, markSize),
    ) {
        val edge = markStroke(7.5F)
        drawPath(ring, Gold300, alpha = 0.7F, style = edge)
        drawPath(strokes, Gold300, alpha = 0.7F, style = edge)

        val fill = markStroke(5F)
        drawPath(ring, light, style = fill)
        drawPath(strokes, light, style = fill)
    }
}

private fun DrawScope.drawSoftEllipse(
    center: Offset,
    radii: Size,
    stops: Array<Pair<Float, Color>>,
    alpha: Float,
) {
    if (alpha <= 0F || radii.width <= 0F || radii.height <= 0F) return

    scale(scaleX = 1F, scaleY = radii.height / radii.width, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(*stops, center = center, radius = radii.width),
            radius = radii.width,
            center = center,
            alpha = alpha.coerceIn(0F, 1F),
            blendMode = BlendMode.Screen,
        )
    }
}

private fun DrawScope.drawMasked(
    bounds: Rect,
    mask: Brush,
    block: DrawScope.() -> Unit,
) {
    drawContext.canvas.saveLayer(bounds, Paint())
    block()
    drawRect(brush = mask, topLeft = bounds.topLeft, size = bounds.size, blendMode = BlendMode.DstIn)
    drawContext.canvas.restore()
}

private data class TrailPoint(
    val position: Offset,
    val born: Long,
)

private data class Spark(
    val position: Offset,
    val velocity: Offset,
    val born: Long,
    val radius: Float,
    val seed: Float,
)

/** Santa's sleigh crossing the sky along an arc every cycle, leaving a fading trail and sparks. */
private class SleighFlight {
    private var trail = emptyList<TrailPoint>()
    private var sparks = emptyList<Spark>()
    private var sparkDebt = 0F
    private var lastElapsed = 0L

    fun draw(
        scope: DrawScope,
        sprite: ImageBitmap,
        laneY: Float,
        elapsed: Long,
    ) = with(scope) {
        val step = (elapsed - lastElapsed).coerceIn(0L, 100L)
        lastElapsed = elapsed

        val sleighWidth = (size.width * 0.055F).coerceIn(52.dp.toPx(), 110.dp.toPx())
        val sleighHeight = sleighWidth * SLEIGH_RATIO
        val arc = min(min(size.width * 0.07F, size.height * 0.06F), 32.dp.toPx())

        trail = trail.filter { elapsed - it.born < TRAIL_LIFE }
        sparks = sparks.filter { elapsed - it.born < SPARK_LIFE }

        val clock = elapsed - START_DELAY
        val phase = if (clock < 0) -1L else clock % CYCLE
        if (phase in 0..FLIGHT) {
            val path = FlightPath(width = size.width, laneY = laneY, arc = arc, sleighWidth = sleighWidth)
            val (point, angle) = path.at(ease(phase.toFloat() / FLIGHT))
            val bob = sin(elapsed / 280F) * sleighHeight * 0.04F
            val sway = sin(elapsed / 340F) * 0.025F
            val center = point.copy(y = point.y + bob)
            val anchor = center + rotate(
                Offset(TRAIL_ANCHOR_X * sleighWidth, TRAIL_ANCHOR_Y * sleighHeight),
                angle + sway,
            )

            trail = trail + TrailPoint(anchor, elapsed)
            emitSparks(anchor = anchor, elapsed = elapsed, step = step, sleighWidth = sleighWidth)
            drawTrail(elapsed = elapsed, sleighWidth = sleighWidth)
            drawSparks(elapsed)
            drawSleigh(sprite = sprite, center = center, angle = angle + sway, width = sleighWidth)
        } else {
            drawTrail(elapsed = elapsed, sleighWidth = sleighWidth)
            drawSparks(elapsed)
        }
    }

    private fun DrawScope.emitSparks(
        anchor: Offset,
        elapsed: Long,
        step: Long,
        sleighWidth: Float,
    ) {
        sparkDebt += step / 1_000F * SPARKS_PER_SECOND
        val count = sparkDebt.toInt()
        sparkDebt -= count
        val scale = sleighWidth / 90F

        sparks = sparks + List(count) {
            Spark(
                position = anchor + Offset(
                    (Random.nextFloat() - 0.5F) * 4F * scale,
                    (Random.nextFloat() - 0.5F) * 4F * scale,
                ),
                velocity = Offset(
                    (Random.nextFloat() - 0.5F) * 8F * scale,
                    (Random.nextFloat() * 6F + 2F) * scale,
                ),
                born = elapsed,
                radius = (0.35F + Random.nextFloat() * 0.75F) * scale,
                seed = Random.nextFloat() * PI.toFloat() * 2F,
            )
        }
    }

    private fun DrawScope.drawTrail(
        elapsed: Long,
        sleighWidth: Float,
    ) {
        trail.zipWithNext { previous, point ->
            val age = (elapsed - point.born).toFloat()
            val life = 1F - age / TRAIL_LIFE
            val fadeIn = min(1F, age / TRAIL_FADE_IN)
            val strength = (life * life * fadeIn).coerceIn(0F, 1F)

            drawLine(
                color = Gold300,
                start = previous.position,
                end = point.position,
                strokeWidth = sleighWidth * 0.06F,
                cap = StrokeCap.Round,
                alpha = strength * 0.1F,
            )
            drawLine(
                color = Gold50,
                start = previous.position,
                end = point.position,
                strokeWidth = max(0.6.dp.toPx(), sleighWidth * 0.01F),
                cap = StrokeCap.Round,
                alpha = strength * 0.55F,
            )
        }
    }

    private fun DrawScope.drawSparks(elapsed: Long) {
        val gravity = 3.dp.toPx()
        sparks.forEach { spark ->
            val age = (elapsed - spark.born).toFloat()
            val life = 1F - age / SPARK_LIFE
            val wave = max(0F, sin(age * 0.012F + spark.seed))
            val seconds = age / 1_000F

            drawCircle(
                color = Shade10,
                radius = spark.radius,
                center = spark.position + spark.velocity * seconds + Offset(0F, gravity * seconds * seconds),
                alpha = (life * (0.25F + 0.75F * wave * wave)).coerceIn(0F, 1F),
            )
        }
    }

    private fun DrawScope.drawSleigh(
        sprite: ImageBitmap,
        center: Offset,
        angle: Float,
        width: Float,
    ) {
        val spriteSize = IntSize(width.toInt(), (width * sprite.height / sprite.width).toInt())
        val topLeft = IntOffset((center.x - width / 2).toInt(), (center.y - spriteSize.height / 2).toInt())
        val rim = max(1F, 1.dp.toPx()).toInt()

        rotateRad(radians = angle, pivot = center) {
            drawImage(
                image = sprite,
                dstOffset = topLeft,
                dstSize = spriteSize,
                alpha = 0.85F,
                colorFilter = ColorFilter.tint(Blue100, BlendMode.SrcIn),
            )
            drawImage(
                image = sprite,
                dstOffset = topLeft + IntOffset(0, rim),
                dstSize = spriteSize,
                colorFilter = ColorFilter.tint(Shade940, BlendMode.SrcIn),
            )
        }
    }

    private class FlightPath(
        width: Float,
        laneY: Float,
        arc: Float,
        sleighWidth: Float,
    ) {
        private val start = Offset(-sleighWidth, laneY + arc)
        private val control = Offset(width / 2, laneY - arc * 1.3F)
        private val end = Offset(width + sleighWidth, laneY - arc * 0.1F)

        fun at(progress: Float): Pair<Offset, Float> {
            val inverse = 1F - progress
            val point = start * (inverse * inverse) + control * (2F * inverse * progress) + end * (progress * progress)
            val tangent = (control - start) * (2F * inverse) + (end - control) * (2F * progress)
            return point to atan2(tangent.y, tangent.x)
        }
    }

    private companion object {
        const val START_DELAY = 2_400L
        const val CYCLE = 16_000L
        const val FLIGHT = 9_000L
        const val TRAIL_LIFE = 1_600F
        const val TRAIL_FADE_IN = 250F
        const val SPARK_LIFE = 2_600F
        const val SPARKS_PER_SECOND = 22F
        const val SLEIGH_RATIO = 590F / 1220F
        const val TRAIL_ANCHOR_X = -0.4F
        const val TRAIL_ANCHOR_Y = 0.3F

        fun ease(progress: Float): Float {
            return progress * 0.75F + 0.25F * (0.5F - 0.5F * cos(PI.toFloat() * progress))
        }

        fun rotate(
            point: Offset,
            angle: Float,
        ): Offset {
            return Offset(
                x = point.x * cos(angle) - point.y * sin(angle),
                y = point.x * sin(angle) + point.y * cos(angle),
            )
        }
    }
}
