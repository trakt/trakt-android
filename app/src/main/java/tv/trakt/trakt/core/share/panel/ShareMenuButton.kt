package tv.trakt.trakt.core.share.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.shareIconRes
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.LocalSheetDismiss
import tv.trakt.trakt.ui.components.buttons.GhostButton

internal val LocalOpenShare = staticCompositionLocalOf<(ShareTarget) -> Unit> { {} }

@Composable
internal fun ShareMenuButton(
    target: ShareTarget,
    modifier: Modifier = Modifier,
    iconSpace: Dp = 16.dp,
    enabled: Boolean = true,
) {
    val openShare = LocalOpenShare.current
    val dismissSheet = LocalSheetDismiss.current

    GhostButton(
        enabled = enabled,
        text = stringResource(R.string.button_text_share),
        onClick = {
            dismissSheet { openShare(target) }
        },
        icon = painterResource(shareIconRes()),
        iconSize = 22.dp,
        iconSpace = iconSpace,
        modifier = modifier.graphicsLayer {
            translationX = -6.dp.toPx()
        },
    )
}
