package tv.trakt.trakt.common.ui.composables

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

private val SpoilerBlurRadius = 6.dp

@Composable
fun Modifier.spoilerBlur(
    radius: Dp = SpoilerBlurRadius,
    edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Unbounded,
): Modifier {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return blur(radius, edgeTreatment)
    }

    val style = remember(radius, edgeTreatment) {
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(radius)
            blurredEdgeTreatment(edgeTreatment)
            noiseFactor(0F)
        }
    }

    return hazeBlur(
        input = HazeInput.Content,
        style = style,
        performanceMode = HazePerformanceMode.Performance,
    )
}
