package tv.trakt.trakt.core.main.ui.seasonal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

internal data class SplashGreetingStyle(
    val titleDelayMillis: Int = 900,
    val titleDurationMillis: Int = 800,
    val maxWidth: Dp = 320.dp,
    val textShadow: Shadow? = null,
    val textColor: Color = Color.White,
    val signoffLetterSpacing: TextUnit = 2.sp,
)

@Composable
internal fun SplashGreeting(
    animate: Boolean,
    text: String,
    signoffColor: Color,
    modifier: Modifier = Modifier,
    style: SplashGreetingStyle = SplashGreetingStyle(),
    title: @Composable (intro: () -> Float) -> Unit,
) {
    val titleIntro = rememberSplashIntro(
        animate = animate,
        delayMillis = style.titleDelayMillis,
        durationMillis = style.titleDurationMillis,
        easing = SplashEaseOutQuint,
    )
    val textIntro = rememberSplashIntro(animate = animate, delayMillis = 1_200, durationMillis = 600)
    val signoffIntro = rememberSplashIntro(animate = animate, delayMillis = 1_400, durationMillis = 600)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.widthIn(max = style.maxWidth),
    ) {
        title { titleIntro.value }
        Text(
            text = text,
            style = TraktTheme.typography.paragraphSmall.copy(shadow = style.textShadow),
            color = style.textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 8.dp)
                .riseIn { textIntro.value },
        )
        Text(
            text = stringResource(R.string.text_seasonal_greeting_signoff).uppercase(),
            style = TraktTheme.typography.meta.copy(
                letterSpacing = style.signoffLetterSpacing,
                shadow = style.textShadow,
            ),
            color = signoffColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.riseIn { signoffIntro.value },
        )
    }
}

private fun Modifier.riseIn(progress: () -> Float): Modifier {
    return graphicsLayer {
        val value = progress()
        alpha = value
        translationY = (1F - value) * 12.dp.toPx()
    }
}
