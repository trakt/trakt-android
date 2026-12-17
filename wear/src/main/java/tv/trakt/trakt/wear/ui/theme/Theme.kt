package tv.trakt.trakt.wear.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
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

@Composable
internal fun TraktTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTraktColors provides DarkColors) {
        MaterialTheme(
            colorScheme = ColorScheme(
                primary = DarkColors.accent,
                onPrimary = DarkColors.textPrimaryOnAccent,
                background = DarkColors.backgroundPrimary,
                onBackground = DarkColors.textPrimary,
                onSurface = DarkColors.textPrimary,
                onSurfaceVariant = DarkColors.textSecondary,
            ),
            content = content,
        )
    }
}
