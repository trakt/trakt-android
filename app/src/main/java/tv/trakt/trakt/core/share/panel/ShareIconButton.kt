package tv.trakt.trakt.core.share.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.analytics.experiments.ExperimentVariant
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.core.share.LocalShareIconVariant
import tv.trakt.trakt.core.share.shareIconRes
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.ui.theme.TraktTheme

/** Share icon that keeps a 48dp touch area while taking up only [size] in the layout. */
@Composable
internal fun ShareIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Box(
        contentAlignment = Center,
        modifier = modifier.size(size),
    ) {
        Box(
            contentAlignment = Center,
            modifier = Modifier
                .requiredSize(48.dp)
                .onClick(onClick = onClick),
        ) {
            Icon(
                painter = painterResource(shareIconRes()),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier.size(size),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Row {
            ShareIconButton(onClick = {})
            CompositionLocalProvider(LocalShareIconVariant provides ExperimentVariant.Test) {
                ShareIconButton(onClick = {})
            }
        }
    }
}
