package tv.trakt.trakt.core.main.ui.seasonal

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis

internal val SplashEaseInOut = CubicBezierEasing(0.42F, 0F, 0.58F, 1F)
internal val SplashEaseOut = CubicBezierEasing(0F, 0F, 0.58F, 1F)

private const val SETTLED_MILLIS = 6_000L

/**
 * Milliseconds since the splash appeared. Read it only inside draw or layer blocks so each frame
 * redraws without recomposing. Stays at a settled moment when [animate] is false.
 */
@Composable
internal fun rememberSplashClock(animate: Boolean): LongState {
    val clock = remember { mutableLongStateOf(if (animate) 0L else SETTLED_MILLIS) }

    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) {
            withFrameMillis { clock.longValue = it - start }
        }
    }

    return clock
}

/** Piecewise animation curve over 0 to 1 progress, easing each segment between two frames. */
internal class SplashKeyframes(
    vararg frames: Pair<Float, Float>,
    private val easing: Easing = SplashEaseInOut,
) {
    private val times = frames.map { it.first }.toFloatArray()
    private val values = frames.map { it.second }.toFloatArray()

    fun at(progress: Float): Float {
        val index = times.indexOfFirst { it >= progress }
        return when {
            index <= 0 -> {
                values.first()
            }
            else -> {
                val start = times[index - 1]
                val fraction = (progress - start) / (times[index] - start)
                val eased = easing.transform(fraction)
                values[index - 1] + (values[index] - values[index - 1]) * eased
            }
        }
    }
}

/** Progress of a one-shot animation that starts after [delay] and lasts [duration] milliseconds. */
internal fun oneShot(
    elapsed: Long,
    delay: Int,
    duration: Int,
    easing: Easing = LinearEasing,
): Float {
    val progress = ((elapsed - delay).toFloat() / duration).coerceIn(0F, 1F)
    return easing.transform(progress)
}

/** Progress of a looping animation, or null before it starts after [delay] milliseconds. */
internal fun loop(
    elapsed: Long,
    delay: Int,
    duration: Int,
): Float? {
    if (elapsed < delay) return null
    return ((elapsed - delay) % duration).toFloat() / duration
}

/** Looping progress that runs forward then backward, as a CSS `alternate` animation does. */
internal fun alternate(
    elapsed: Long,
    delay: Int,
    duration: Int,
    easing: Easing = SplashEaseInOut,
): Float? {
    if (elapsed < delay) return null
    val cycle = (elapsed - delay) / duration
    val progress = ((elapsed - delay) % duration).toFloat() / duration
    val forward = if (cycle % 2 == 0L) progress else 1F - progress
    return easing.transform(forward)
}
