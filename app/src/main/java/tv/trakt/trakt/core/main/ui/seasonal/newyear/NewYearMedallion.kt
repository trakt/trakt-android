package tv.trakt.trakt.core.main.ui.seasonal.newyear

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import tv.trakt.trakt.common.ui.theme.colors.Amber100
import tv.trakt.trakt.common.ui.theme.colors.Orange300
import tv.trakt.trakt.common.ui.theme.colors.Shade10
import tv.trakt.trakt.common.ui.theme.colors.Shade200
import tv.trakt.trakt.common.ui.theme.colors.Shade50
import tv.trakt.trakt.common.ui.theme.colors.Shade80
import tv.trakt.trakt.core.main.ui.seasonal.Gold200
import tv.trakt.trakt.core.main.ui.seasonal.Gold50
import tv.trakt.trakt.core.main.ui.seasonal.SplashEaseOut
import tv.trakt.trakt.core.main.ui.seasonal.SplashEaseOutQuint
import tv.trakt.trakt.core.main.ui.seasonal.SplashKeyframes
import tv.trakt.trakt.core.main.ui.seasonal.SplashTraktMark
import tv.trakt.trakt.core.main.ui.seasonal.drawMarkLine
import tv.trakt.trakt.core.main.ui.seasonal.lerpLine
import tv.trakt.trakt.core.main.ui.seasonal.markStroke
import tv.trakt.trakt.core.main.ui.seasonal.oneShot
import tv.trakt.trakt.core.main.ui.seasonal.rememberSplashClock
import tv.trakt.trakt.core.main.ui.seasonal.withinTraktMark
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private const val CLOCK_SCALE = 1.1F
private const val MARK_SCALE = 0.54F
private const val GLOW_SCALE = 2.8F
private const val STRIKE_SCALE = 1.24F
private const val MARK_WIDTH = 6.4F
private const val FRAME_MILLIS = 1000F / 60F
private const val MAX_STEP = 4F
private const val REACH_PER_POWER = 45F

private val HandEasing = CubicBezierEasing(0.65F, 0F, 0.35F, 1F)
private val SweepEasing = CubicBezierEasing(0.45F, 0F, 0.2F, 1F)
private val SnapEasing = CubicBezierEasing(0.2F, 0.7F, 0.2F, 1F)

private val HourHand = Offset(30F, 34F) to Offset(30F, -2F)
private val MinuteHand = Offset(30F, 37F) to Offset(30F, -20F)

private val ChromeBrush = Brush.linearGradient(
    0F to Shade50,
    0.45F to Shade80,
    1F to Shade200,
    start = Offset(4F, 0F),
    end = Offset(34F, 60F),
)

private val ShadowBrush = Brush.linearGradient(listOf(Color.Black.copy(alpha = 0.45F), Color.Black.copy(alpha = 0.45F)))

private val GlowOpacity = SplashKeyframes(0F to 0F, 0.19F to 0.75F, 0.5F to 0.75F, 0.58F to 1F, 1F to 0.75F)
private val GlowScale = SplashKeyframes(0F to 0.6F, 0.19F to 1F, 0.5F to 1F, 0.58F to 1.08F, 1F to 1F)
private val StrikeOpacity = SplashKeyframes(0F to 0F, 0.3F to 1F, 1F to 0F, easing = SplashEaseOut)
private val StrikeScale = SplashKeyframes(0F to 0.7F, 0.3F to 0.95F, 1F to 1.15F, easing = SplashEaseOut)

private data class MidnightBurst(
    val x: Float,
    val y: Float,
    val size: Float,
    val delay: Long,
)

private val MidnightBursts = listOf(
    MidnightBurst(x = 0F, y = 0F, size = 2F, delay = 2_400),
    MidnightBurst(x = -1.35F, y = -0.55F, size = 1.05F, delay = 2_600),
    MidnightBurst(x = 1.45F, y = -0.3F, size = 0.95F, delay = 2_750),
    MidnightBurst(x = -0.7F, y = -1.25F, size = 0.8F, delay = 3_050),
    MidnightBurst(x = 0.85F, y = -1.15F, size = 0.85F, delay = 3_250),
)
private val MidnightColors = listOf(Amber100, Shade10, Gold200)

/** Fireworks over the clock at midnight, stepped by the splash clock. */
private class MidnightFireworks {
    private val active = mutableListOf<FireworkBurst>()
    private var launched = 0
    private var lastElapsed = -1L

    fun DrawScope.drawAt(
        elapsed: Long,
        clockSize: Float,
    ) {
        val frames = if (lastElapsed < 0) 0F else ((elapsed - lastElapsed) / FRAME_MILLIS).coerceIn(0F, MAX_STEP)
        lastElapsed = elapsed

        while (launched < MidnightBursts.size && elapsed >= MidnightBursts[launched].delay) {
            val burst = MidnightBursts[launched]
            active += FireworkBurst(
                center = center + Offset(burst.x * clockSize, burst.y * clockSize),
                power = burst.size * clockSize / density / REACH_PER_POWER,
                color = MidnightColors[launched % MidnightColors.size],
                density = density,
            )
            launched++
        }

        active.removeAll { !it.step(frames) }
        active.forEach { with(it) { draw() } }
    }
}

internal fun medallionSize(maxHeight: Dp): Dp {
    return minOf(176.dp, maxHeight * 0.24F)
}

/** The midnight clock, whose hands strike twelve and fold into the Trakt mark. */
@Composable
internal fun NewYearMedallion(
    size: Dp,
    animate: Boolean,
    clock: LongState,
    modifier: Modifier = Modifier,
) {
    val clockSize = size * CLOCK_SCALE
    val fireworks = remember { MidnightFireworks() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.requiredSize(size * GLOW_SCALE)) {
            drawGlow(elapsed = clock.longValue)
        }

        if (animate) {
            Canvas(modifier = Modifier.requiredSize(clockSize)) {
                with(fireworks) { drawAt(elapsed = clock.longValue, clockSize = this@Canvas.size.width) }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .requiredSize(clockSize)
                .graphicsLayer {
                    val progress = oneShot(clock.longValue, delay = 150, duration = 1_100, easing = SplashEaseOutQuint)
                    val scale = lerp(0.94F, 1F, progress)
                    alpha = progress
                    scaleX = scale
                    scaleY = scale
                    translationY = (1F - progress) * 12.dp.toPx()
                },
        ) {
            Image(
                painter = painterResource(R.drawable.img_new_year_clock),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                drawStrike(elapsed = clock.longValue)
                drawMark(elapsed = clock.longValue)
            }
        }
    }
}

private fun DrawScope.drawGlow(elapsed: Long) {
    val progress = oneShot(elapsed, delay = 0, duration = 4_800)
    val radius = size.minDimension / 2 * GlowScale.at(progress)
    drawCircle(
        brush = Brush.radialGradient(
            0F to Gold200.copy(alpha = 0.4F),
            0.24F to Gold200.copy(alpha = 0.22F),
            0.42F to Orange300.copy(alpha = 0.1F),
            0.58F to Orange300.copy(alpha = 0.03F),
            0.7F to Color.Transparent,
            center = center,
            radius = radius,
        ),
        radius = radius,
        alpha = GlowOpacity.at(progress),
    )
}

private fun DrawScope.drawStrike(elapsed: Long) {
    if (elapsed < 2_400 || elapsed > 3_500) return
    val progress = oneShot(elapsed, delay = 2_400, duration = 1_100)
    val radius = size.minDimension / 2 * STRIKE_SCALE * StrikeScale.at(progress)
    drawCircle(
        brush = Brush.radialGradient(
            0F to Gold50.copy(alpha = 0.24F),
            0.4F to Gold200.copy(alpha = 0.08F),
            0.68F to Color.Transparent,
            center = center,
            radius = radius,
        ),
        radius = radius,
        alpha = StrikeOpacity.at(progress),
        blendMode = BlendMode.Screen,
    )
}

private fun DrawScope.drawMark(elapsed: Long) {
    val markSize = size.minDimension * MARK_SCALE
    val topLeft = Offset((size.width - markSize) / 2, (size.height - markSize) / 2)
    val shadowOffset = Offset(0F, size.minDimension * 0.006F)

    listOf(true, false).forEach { isShadow ->
        withinTraktMark(
            topLeft = topLeft + if (isShadow) shadowOffset else Offset.Zero,
            size = Size(markSize, markSize),
        ) {
            val brush = if (isShadow) ShadowBrush else ChromeBrush
            drawMarkFrame(elapsed = elapsed, brush = brush)
        }
    }
}

private fun DrawScope.drawMarkFrame(
    elapsed: Long,
    brush: Brush,
) {
    val handMorph = oneShot(elapsed, delay = 2_600, duration = 700, easing = HandEasing)
    val handWidth = { from: Float -> lerp(from, MARK_WIDTH, handMorph) }

    val ringProgress = oneShot(elapsed, delay = 3_100, duration = 900, easing = HandEasing)
    if (elapsed >= 3_100) {
        drawPath(
            path = SplashTraktMark.ringPath(progress = ringProgress),
            brush = brush,
            style = markStroke(MARK_WIDTH),
        )
    }

    drawMarkLine(
        line = lerpLine(HourHand, SplashTraktMark.ShortStroke, handMorph),
        brush = brush,
        width = handWidth(3.4F),
    )

    val sweep = oneShot(elapsed, delay = 800, duration = 1_600, easing = SweepEasing)
    rotate(degrees = lerp(-90F, 0F, sweep), pivot = SplashTraktMark.Center) {
        drawMarkLine(
            line = lerpLine(MinuteHand, SplashTraktMark.LongStroke, handMorph),
            brush = brush,
            width = handWidth(2F),
        )
    }

    val capRadius = lerp(3.2F, 0F, oneShot(elapsed, delay = 2_600, duration = 500, easing = HandEasing))
    if (capRadius > 0F) {
        drawCircle(brush = brush, radius = capRadius, center = SplashTraktMark.Center)
    }

    drawGrowingStroke(
        line = SplashTraktMark.BackStroke,
        progress = oneShot(elapsed, delay = 3_050, duration = 450, easing = SnapEasing),
        visible = elapsed >= 3_050,
        brush = brush,
    )
    drawGrowingStroke(
        line = SplashTraktMark.TickStroke,
        progress = oneShot(elapsed, delay = 3_200, duration = 350, easing = SnapEasing),
        visible = elapsed >= 3_200,
        brush = brush,
    )
}

private fun DrawScope.drawGrowingStroke(
    line: Pair<Offset, Offset>,
    progress: Float,
    visible: Boolean,
    brush: Brush,
) {
    if (!visible) return
    drawMarkLine(
        line = line.first to lerp(line.first, line.second, progress),
        brush = brush,
        width = MARK_WIDTH,
    )
}

@Preview
@Composable
private fun Preview() {
    TraktTheme {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(Color.Black)
                .padding(80.dp),
        ) {
            NewYearMedallion(
                size = 176.dp,
                animate = false,
                clock = rememberSplashClock(animate = false),
            )
        }
    }
}
