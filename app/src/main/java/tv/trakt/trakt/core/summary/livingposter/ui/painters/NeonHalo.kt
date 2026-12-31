package tv.trakt.trakt.core.summary.livingposter.ui.painters

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val HALO_WIDTH = 160
private const val MAX_VALUE = 255F
private const val BLUR_PASSES = 3
private const val WHITE_REMOVED = 0.7F
private const val DARK_TUBE = 0.25F
private const val LIT_TUBE = 0.6F
private const val BRIGHTEST_GLOW = 0.5F

private enum class Spread(
    val radius: Float,
    val strength: Float,
) {
    Near(radius = 0.008F, strength = 0.8F),
    Far(radius = 0.028F, strength = 2.6F),
}

private class Plane(
    val values: FloatArray,
    val width: Int,
    val height: Int,
)

/** The light a neon sign's flickering tubes spill, taken from its [layer] where the motion [map] marks them. */
internal fun createNeonHalo(
    layer: Bitmap,
    map: Bitmap,
): Bitmap {
    val width = HALO_WIDTH
    val height = max(1, (HALO_WIDTH.toFloat() * layer.height / layer.width).roundToInt())
    val halo = toNeonHalo(
        layer = layer.readScaled(width, height),
        map = map.readScaled(width, height),
        width = width,
        height = height,
    )

    return createBitmap(width, height).apply { setPixels(halo, 0, width, 0, 0, width, height) }
}

private fun Bitmap.readScaled(
    width: Int,
    height: Int,
): IntArray {
    val readable = if (config == Bitmap.Config.HARDWARE) {
        checkNotNull(copy(Bitmap.Config.ARGB_8888, false))
    } else {
        this
    }
    val pixels = IntArray(width * height)
    readable.scale(width, height).getPixels(pixels, 0, width, 0, 0, width, height)

    return pixels
}

private fun toNeonHalo(
    layer: IntArray,
    map: IntArray,
    width: Int,
    height: Int,
): IntArray {
    val (red, green, blue) = tubeLight(layer, map).map { values ->
        toGlow(Plane(values, width, height))
    }

    return IntArray(width * height) { Color.rgb(red[it], green[it], blue[it]) }
}

private fun tubeLight(
    layer: IntArray,
    map: IntArray,
): List<FloatArray> {
    val light = List(3) { FloatArray(layer.size) }

    layer.indices.forEach { index ->
        val tube = Color.red(map[index]) / MAX_VALUE
        val isFlickering = Color.blue(map[index]) > 0
        if (tube == 0F || !isFlickering) return@forEach

        val pixel = layer[index]
        val red = Color.red(pixel) / MAX_VALUE
        val green = Color.green(pixel) / MAX_VALUE
        val blue = Color.blue(pixel) / MAX_VALUE
        val lit = (maxOf(red, green, blue) - DARK_TUBE) / (LIT_TUBE - DARK_TUBE)
        val amount = tube * (Color.alpha(pixel) / MAX_VALUE) * lit.coerceIn(0F, 1F)
        val white = minOf(red, green, blue) * WHITE_REMOVED

        light[0][index] = (red - white) * amount
        light[1][index] = (green - white) * amount
        light[2][index] = (blue - white) * amount
    }

    return light
}

private fun toGlow(light: Plane): IntArray {
    val spreads = Spread.entries.map { spread ->
        spread to blur(light, max(1, (spread.radius * light.width).roundToInt()))
    }

    return IntArray(light.values.size) { index ->
        var glow = 0F
        spreads.forEach { (spread, plane) -> glow += plane.values[index] * spread.strength }
        ((1F - exp(-glow)) * BRIGHTEST_GLOW * MAX_VALUE).roundToInt()
    }
}

private fun blur(
    plane: Plane,
    radius: Int,
): Plane {
    return (1..BLUR_PASSES).fold(plane) { current, _ ->
        blurRowsTransposed(blurRowsTransposed(current, radius), radius)
    }
}

private fun blurRowsTransposed(
    plane: Plane,
    radius: Int,
): Plane {
    val width = plane.width
    val height = plane.height
    val turned = FloatArray(plane.values.size)
    val span = radius * 2 + 1

    repeat(height) { y ->
        val row = y * width

        fun at(x: Int): Float = plane.values[row + max(0, min(width - 1, x))]

        var sum = 0F
        for (x in -radius..radius) sum += at(x)

        repeat(width) { x ->
            turned[x * height + y] = sum / span
            sum += at(x + radius + 1) - at(x - radius)
        }
    }

    return Plane(turned, width = height, height = width)
}
