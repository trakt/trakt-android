package tv.trakt.trakt.core.main.ui.seasonal.christmas

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import tv.trakt.trakt.common.ui.theme.colors.Shade10
import tv.trakt.trakt.core.main.ui.seasonal.SplashParticlePainter
import tv.trakt.trakt.core.main.ui.seasonal.SplashParticles
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val SOFT_MIN_RADIUS = 1.6F
private const val SOFT_SPREAD = 1.7F

private class Snowflake(
    var x: Float,
    var y: Float,
    val radius: Float,
    val speed: Float,
    val drift: Float,
    var phase: Float,
    val phaseStep: Float,
    val sway: Float,
    val alpha: Float,
)

private object SnowPainter : SplashParticlePainter<Snowflake> {
    override val areaPerParticle = 4_500F
    override val maxCount = 260

    override fun DrawScope.create(initial: Boolean): Snowflake {
        val depth = Random.nextFloat().let { it * it }
        return Snowflake(
            x = Random.nextFloat() * size.width,
            y = if (initial) Random.nextFloat() * size.height else -12 * density,
            radius = (0.6F + depth * 4F) * density,
            speed = (0.35F + depth * 1.4F + Random.nextFloat() * 0.3F) * density,
            drift = (0.15F + depth * 0.35F) * density,
            phase = Random.nextFloat() * 2 * PI.toFloat(),
            phaseStep = 0.008F + Random.nextFloat() * 0.02F,
            sway = (0.3F + depth * 0.9F) * density,
            alpha = 0.35F + depth * 0.5F,
        )
    }

    override fun DrawScope.advance(
        particle: Snowflake,
        step: Float,
    ): Boolean {
        with(particle) {
            phase += phaseStep * step
            y += speed * step
            x += (drift + sin(phase) * sway) * step

            if (x > size.width + 20 * density) x = -10 * density

            return y <= size.height + 12 * density
        }
    }

    override fun DrawScope.draw(particle: Snowflake) {
        val center = Offset(particle.x, particle.y)
        if (particle.radius <= SOFT_MIN_RADIUS * density) {
            drawCircle(color = Shade10, radius = particle.radius, center = center, alpha = particle.alpha)
            return
        }

        val radius = particle.radius * SOFT_SPREAD
        drawCircle(
            brush = Brush.radialGradient(
                0F to Shade10,
                0.3F to Shade10,
                1F to Color.Transparent,
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
            alpha = particle.alpha,
        )
    }
}

@Composable
internal fun ChristmasSnow(modifier: Modifier = Modifier) {
    SplashParticles(painter = SnowPainter, modifier = modifier)
}
