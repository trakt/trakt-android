package tv.trakt.trakt.wear.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import tv.trakt.trakt.common.ui.theme.colors.DarkColors
import tv.trakt.trakt.common.ui.theme.colors.TraktColors

internal val LocalTraktColors = staticCompositionLocalOf { TraktColors() }

internal object TraktTheme {
    val colors: TraktColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTraktColors.current
}

// Watch screens are built on pure black to save battery on OLED displays,
// and the lighter accent shade keeps its contrast there.
private val WearColors = DarkColors.copy(
    accent = DarkColors.accentPalette.shade400,
    backgroundPrimary = Color.Black,
)

@Composable
internal fun TraktTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTraktColors provides WearColors) {
        MaterialTheme(
            colorScheme = ColorScheme(
                primary = WearColors.accent,
                onPrimary = WearColors.textPrimaryOnAccent,
                background = WearColors.backgroundPrimary,
                onBackground = WearColors.textPrimary,
                onSurface = WearColors.textPrimary,
                onSurfaceVariant = WearColors.textSecondary,
            ),
            typography = RoundedTypography,
            content = content,
        )
    }
}
