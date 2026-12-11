package tv.trakt.trakt.core.main.ui.seasonal.christmas

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.util.lerp
import tv.trakt.trakt.common.ui.theme.colors.Blue900
import tv.trakt.trakt.core.main.ui.seasonal.Gold100
import tv.trakt.trakt.core.main.ui.seasonal.Gold200
import tv.trakt.trakt.core.main.ui.seasonal.Gold300
import tv.trakt.trakt.core.main.ui.seasonal.Gold50
import tv.trakt.trakt.core.main.ui.seasonal.SplashFrame
import tv.trakt.trakt.core.main.ui.seasonal.SplashGarland
import tv.trakt.trakt.core.main.ui.seasonal.SplashGreeting
import tv.trakt.trakt.core.main.ui.seasonal.SplashGreetingStyle
import tv.trakt.trakt.core.main.ui.seasonal.rememberSplashClock
import tv.trakt.trakt.resources.R

private val TitleFont = FontFamily(Font(R.font.playfair_display_bold_italic, FontWeight.Bold, FontStyle.Italic))
private val TitleBrush = Brush.verticalGradient(
    0F to Gold50,
    0.35F to Gold100,
    0.62F to Gold300,
    1F to Gold50,
)
private val GreetingStyle = SplashGreetingStyle(
    titleDelayMillis = 500,
    titleDurationMillis = 900,
    maxWidth = 440.dp,
    textShadow = Shadow(color = Color.Black.copy(alpha = 0.8F), offset = Offset(0F, 3F), blurRadius = 24F),
)

@Composable
internal fun ChristmasSplash(
    animate: Boolean,
    onDismiss: () -> Unit,
) {
    val clock = rememberSplashClock(animate)

    SplashFrame(
        scrimColor = Blue900,
        glowColor = null,
        animate = animate,
        onDismiss = onDismiss,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val greetingTop = (maxHeight * 0.1F).coerceIn(64.dp, 112.dp)
            val layout = remember(maxWidth, maxHeight) {
                ChristmasSceneLayout.of(width = maxWidth, height = maxHeight, greetingTop = greetingTop)
            }

            ChristmasSquare(
                layout = layout,
                animate = animate,
                clock = clock,
            )

            if (animate) {
                ChristmasSnow(modifier = Modifier.fillMaxSize())
            }

            SplashGarland(
                image = R.drawable.img_christmas_garland,
                height = 24.dp,
                animate = animate,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars),
            )

            SplashGreeting(
                animate = animate,
                text = stringResource(R.string.text_seasonal_greeting_christmas),
                signoffColor = Gold200,
                style = GreetingStyle,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = greetingTop)
                    .padding(horizontal = 24.dp),
            ) { intro ->
                ChristmasTitle(
                    text = stringResource(R.string.header_seasonal_greeting_christmas),
                    fontSize = minOf(maxWidth * 0.1F, maxHeight * 0.09F).coerceIn(40.dp, 80.dp),
                    intro = intro,
                )
            }
        }
    }
}

@Composable
private fun ChristmasTitle(
    text: String,
    fontSize: Dp,
    intro: () -> Float,
) {
    val density = LocalDensity.current
    val style = remember(fontSize, density) {
        with(density) {
            TextStyle(
                fontFamily = TitleFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = fontSize.toSp(),
                letterSpacing = (-0.01).em,
                lineHeight = 1.1.em,
                brush = TitleBrush,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.6F),
                    offset = Offset(0F, 2.dp.toPx()),
                    blurRadius = 2.dp.toPx(),
                ),
            )
        }
    }

    Text(
        text = text,
        style = style,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .graphicsLayer {
                val progress = intro()
                val scale = lerp(0.8F, 1F, progress)
                alpha = progress
                scaleX = scale
                scaleY = scale
            },
    )
}
