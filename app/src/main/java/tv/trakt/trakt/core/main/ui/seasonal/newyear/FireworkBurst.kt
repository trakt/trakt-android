package tv.trakt.trakt.core.main.ui.seasonal.newyear

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val LIFE = 170F
private const val FLASH_UNTIL = 0.88F
private const val CRACKLE_FROM = 0.35F
private const val GRAVITY = 0.026F
private const val DRAG = 0.978F
private const val TRAIL_POINTS = 7

private class BurstSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val trail: ArrayDeque<Offset> = ArrayDeque(TRAIL_POINTS + 1),
)

/**
 * One firework explosion. Positions are in pixels, [power] is the spark speed in density
 * independent pixels per 60 fps frame.
 */
internal class FireworkBurst(
    private val center: Offset,
    private val power: Float,
    private val color: Color,
    private val density: Float,
) {
    private var life = LIFE
    private val path = Path()
    private val sparks = createSparks()

    /** Advances by [frames] 60 fps frames and returns false once the burst has faded out. */
    fun step(frames: Float): Boolean {
        val drag = DRAG.pow(frames)
        sparks.forEach { spark ->
            spark.trail.addLast(Offset(spark.x, spark.y))
            if (spark.trail.size > TRAIL_POINTS) spark.trail.removeFirst()
            spark.vx *= drag
            spark.vy = spark.vy * drag + GRAVITY * density * frames
            spark.x += spark.vx * frames
            spark.y += spark.vy * frames
        }
        life -= frames
        return life > 0
    }

    fun DrawScope.draw() {
        val fade = life / LIFE
        if (fade > FLASH_UNTIL) drawFlash(fade)

        val alpha = (fade * 1.5F).coerceAtMost(1F)
        if (fade < CRACKLE_FROM) {
            val dot = 1.8F * density
            sparks.forEach { spark ->
                if (Random.nextFloat() < 0.4F) return@forEach
                drawRect(
                    color = color,
                    topLeft = Offset(spark.x - dot / 2, spark.y - dot / 2),
                    size = Size(dot, dot),
                    alpha = alpha,
                    blendMode = BlendMode.Plus,
                )
            }
            return
        }

        path.reset()
        sparks.forEach { spark ->
            path.moveTo(spark.x, spark.y)
            spark.trail.reversed().forEach { path.lineTo(it.x, it.y) }
        }
        drawPath(
            path = path,
            color = color,
            alpha = alpha * 0.22F,
            style = Stroke(width = 3.2F * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
            blendMode = BlendMode.Plus,
        )
        drawPath(
            path = path,
            color = color,
            alpha = alpha,
            style = Stroke(width = 1.2F * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
            blendMode = BlendMode.Plus,
        )
    }

    private fun createSparks(): List<BurstSpark> {
        val count = (36 + power * 14).roundToInt()
        return List(count) { index ->
            val angle = index.toFloat() / count * 2 * PI.toFloat() + Random.nextFloat() * 0.1F
            val reach = power * density * (0.78F + Random.nextFloat() * 0.22F)
            BurstSpark(x = center.x, y = center.y, vx = cos(angle) * reach, vy = sin(angle) * reach)
        }
    }

    private fun DrawScope.drawFlash(fade: Float) {
        val radius = (26 + power * 14) * density
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color, Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
            alpha = (fade - FLASH_UNTIL) / (1 - FLASH_UNTIL) * 0.4F,
            blendMode = BlendMode.Plus,
        )
    }
}
