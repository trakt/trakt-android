package tv.trakt.trakt.core.main.ui.seasonal.newyear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.util.lerp
import tv.trakt.trakt.common.ui.theme.colors.Blue100
import tv.trakt.trakt.common.ui.theme.colors.Blue200
import tv.trakt.trakt.common.ui.theme.colors.Blue50
import tv.trakt.trakt.common.ui.theme.colors.Shade10
import tv.trakt.trakt.common.ui.theme.colors.Shade200
import tv.trakt.trakt.common.ui.theme.colors.Shade300
import tv.trakt.trakt.common.ui.theme.colors.Shade400
import tv.trakt.trakt.core.main.ui.seasonal.SplashEaseInOut
import tv.trakt.trakt.core.main.ui.seasonal.SplashEaseOutQuint
import tv.trakt.trakt.core.main.ui.seasonal.oneShot
import tv.trakt.trakt.core.main.ui.seasonal.rememberSplashClock
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val YearFont = FontFamily(Font(R.font.playfair_display_regular, FontWeight.Normal))
private val YearBrush = Brush.verticalGradient(
    0F to Shade10,
    0.45F to Blue50,
    1F to Shade200,
)
private val TitleBrush = Brush.linearGradient(
    0F to Shade300,
    0.3F to Shade10,
    0.45F to Blue100,
    0.6F to Shade10,
    1F to Shade400,
)
private val RuleWidth = 200.dp

/** Font sizes that follow the splash size. */
internal data class NewYearTitleSize(
    val year: Dp,
    val title: Dp,
) {
    companion object {
        fun of(
            width: Dp,
            height: Dp,
        ): NewYearTitleSize {
            return NewYearTitleSize(
                year = minOf(width * 0.24F, height * 0.15F).coerceIn(64.dp, 144.dp),
                title = minOf(width * 0.08F, height * 0.07F).coerceIn(24.dp, 48.dp),
            )
        }
    }
}

@Composable
internal fun NewYearTitle(
    year: Int,
    size: NewYearTitleSize,
    clock: LongState,
    intro: () -> Float,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
    ) {
        YearText(year = year, fontSize = size.year, clock = clock)

        Canvas(
            modifier = Modifier
                .width(RuleWidth)
                .height(1.dp)
                .graphicsLayer {
                    val progress = oneShot(
                        clock.longValue,
                        delay = 1_000,
                        duration = 1_000,
                        easing = SplashEaseOutQuint,
                    )
                    alpha = progress
                    scaleX = progress
                },
        ) {
            drawRect(
                Brush.horizontalGradient(
                    0F to Color.Transparent,
                    0.5F to Shade10.copy(alpha = 0.55F),
                    1F to Color.Transparent,
                ),
            )
        }

        TitleText(fontSize = size.title, intro = intro)
    }
}

@Composable
private fun YearText(
    year: Int,
    fontSize: Dp,
    clock: LongState,
) {
    val density = LocalDensity.current
    val style = remember(fontSize, density) {
        with(density) {
            TextStyle(
                fontFamily = YearFont,
                fontSize = fontSize.toSp(),
                lineHeight = 0.95.em,
                letterSpacing = 0.04.em,
                brush = YearBrush,
                shadow = Shadow(color = Blue200.copy(alpha = 0.25F), blurRadius = 32.dp.toPx()),
            )
        }
    }

    Text(
        text = year.toString(),
        style = style,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .graphicsLayer {
                val progress = oneShot(
                    clock.longValue,
                    delay = 600,
                    duration = 1_400,
                    easing = SplashEaseOutQuint,
                )
                val scale = lerp(1.06F, 1F, progress)
                alpha = progress
                scaleX = scale
                scaleY = scale
                translationY = (1F - progress) * 8.dp.toPx()
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                val sheen = oneShot(clock.longValue, delay = 3_400, duration = 1_600, easing = SplashEaseInOut)
                if (sheen <= 0F || sheen >= 1F) return@drawWithContent

                val band = size.width * 3F
                val left = lerp(-band, size.width, sheen)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.35F to Color.Transparent,
                        0.5F to Shade10.copy(alpha = 0.9F),
                        0.65F to Color.Transparent,
                        startX = left,
                        endX = left + band,
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
    )
}

@Composable
private fun TitleText(
    fontSize: Dp,
    intro: () -> Float,
) {
    val density = LocalDensity.current
    val style = remember(fontSize, density) {
        with(density) {
            TextStyle(
                fontSize = fontSize.toSp(),
                lineHeight = 1.05.em,
                fontWeight = FontWeight.W700,
                letterSpacing = 0.08.em,
                brush = TitleBrush,
                shadow = Shadow(color = Blue200.copy(alpha = 0.3F), blurRadius = 24.dp.toPx()),
            )
        }
    }

    Text(
        text = stringResource(R.string.header_seasonal_greeting_new_year).uppercase(),
        style = TraktTheme.typography.heading1.merge(style),
        textAlign = TextAlign.Center,
        modifier = Modifier.graphicsLayer {
            val progress = intro()
            val scale = lerp(0.8F, 1F, progress)
            alpha = progress
            scaleX = scale
            scaleY = scale
        },
    )
}

@Preview
@Composable
private fun Preview() {
    TraktTheme {
        Column(
            modifier = Modifier
                .background(Color.Black)
                .padding(24.dp),
        ) {
            NewYearTitle(
                year = 2027,
                size = NewYearTitleSize(year = 112.dp, title = 32.dp),
                clock = rememberSplashClock(animate = false),
                intro = { 1F },
            )
        }
    }
}
