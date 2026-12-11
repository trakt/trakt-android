package tv.trakt.trakt.core.main.ui.seasonal

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp

/** A full-width strip hanging from the top edge, cropped at the sides on narrow screens. */
@Composable
internal fun SplashGarland(
    @DrawableRes image: Int,
    height: Dp,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val intro = rememberSplashIntro(animate = animate, delayMillis = 200, durationMillis = 600)

    Image(
        painter = painterResource(image),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                alpha = intro.value
            },
    )
}
