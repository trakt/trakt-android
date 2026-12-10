package tv.trakt.trakt.core.main.ui.seasonal.newyear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.ui.theme.colors.Blue900
import tv.trakt.trakt.common.ui.theme.colors.Shade100
import tv.trakt.trakt.core.main.ui.seasonal.Gold50
import tv.trakt.trakt.core.main.ui.seasonal.SplashFrame
import tv.trakt.trakt.core.main.ui.seasonal.SplashGarland
import tv.trakt.trakt.core.main.ui.seasonal.SplashGreeting
import tv.trakt.trakt.core.main.ui.seasonal.SplashGreetingStyle
import tv.trakt.trakt.core.main.ui.seasonal.rememberSplashClock
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.model.SeasonalTheme
import tv.trakt.trakt.ui.theme.model.upcomingYear

private val GreetingStyle = SplashGreetingStyle(
    textColor = Shade100.copy(alpha = 0.85F),
    signoffLetterSpacing = 0.28.em,
)

@Composable
internal fun NewYearSplash(
    animate: Boolean,
    onDismiss: () -> Unit,
) {
    val year = remember { SeasonalTheme.NewYear.upcomingYear(nowLocalDay()) }
    val clock = rememberSplashClock(animate)

    SplashFrame(
        scrimColor = Blue900,
        glowColor = null,
        animate = animate,
        onDismiss = onDismiss,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val titleSize = remember(maxWidth, maxHeight) { NewYearTitleSize.of(width = maxWidth, height = maxHeight) }
            val medallionSize = medallionSize(maxHeight)

            NewYearSky(clock = clock)

            if (animate) {
                NewYearParticles(modifier = Modifier.fillMaxSize())
            }

            SplashGarland(
                image = R.drawable.img_new_year_bunting,
                height = 72.dp,
                animate = animate,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars),
            )

            NewYearSkyline(
                height = skylineHeight(maxHeight),
                clock = clock,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(minOf(32.dp, maxHeight * 0.035F)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = minOf(120.dp, maxHeight * 0.16F)),
            ) {
                NewYearMedallion(
                    size = medallionSize,
                    animate = animate,
                    clock = clock,
                )
                SplashGreeting(
                    animate = animate,
                    text = stringResource(R.string.text_seasonal_greeting_new_year),
                    signoffColor = Gold50,
                    style = GreetingStyle,
                ) { intro ->
                    NewYearTitle(
                        year = year,
                        size = titleSize,
                        clock = clock,
                        intro = intro,
                    )
                }
            }
        }
    }
}
