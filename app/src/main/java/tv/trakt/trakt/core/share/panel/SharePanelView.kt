package tv.trakt.trakt.core.share.panel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.toSlugId
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.shareIconRes
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.GhostButton
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun SharePanelView(
    state: SharePanelState,
    modifier: Modifier = Modifier,
    onWhatsAppClick: () -> Unit = {},
    onTelegramClick: () -> Unit = {},
    onCopyLinkClick: () -> Unit = {},
    onImageClick: () -> Unit = {},
    onShareViaClick: () -> Unit = {},
) {
    val enabled = state.url != null

    Column(
        verticalArrangement = spacedBy(0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = spacedBy(2.dp),
        ) {
            Text(
                text = state.target.title,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.heading3,
                maxLines = 1,
                overflow = Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = TraktTheme.typography.heading3.fontSize,
                    minFontSize = 20.sp,
                    stepSize = 2.sp,
                ),
            )
            Text(
                text = stringResource(R.string.header_share_sheet_share),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
            )
        }

        Column(
            verticalArrangement = spacedBy(10.dp),
            modifier = Modifier.padding(top = 16.dp),
        ) {
            ShareButton(
                icon = R.drawable.ic_whatsapp,
                text = stringResource(R.string.button_text_share_whatsapp),
                enabled = enabled,
                onClick = onWhatsAppClick,
            )
            ShareButton(
                icon = R.drawable.ic_telegram,
                text = stringResource(R.string.button_text_share_telegram),
                enabled = enabled,
                onClick = onTelegramClick,
            )
            ShareSeparator()
            ShareButton(
                icon = R.drawable.ic_link,
                text = stringResource(R.string.button_text_media_share_type_link),
                enabled = enabled,
                onClick = onCopyLinkClick,
            )
            if (state.target.image != null) {
                ShareButton(
                    icon = R.drawable.ic_image,
                    text = stringResource(R.string.button_text_media_share_type_image),
                    onClick = onImageClick,
                )
            }
            ShareSeparator()
            ShareButton(
                icon = shareIconRes(),
                text = stringResource(R.string.button_text_share_via),
                enabled = enabled,
                onClick = onShareViaClick,
            )
        }
    }
}

@Composable
private fun ShareSeparator() {
    Spacer(
        modifier = Modifier
            .background(TraktTheme.colors.separator)
            .fillMaxWidth()
            .height(1.dp),
    )
}

@Composable
private fun ShareButton(
    @DrawableRes icon: Int,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    GhostButton(
        enabled = enabled,
        text = text,
        onClick = onClick,
        icon = painterResource(icon),
        iconSize = 22.dp,
        iconSpace = 16.dp,
        modifier = Modifier.graphicsLayer {
            translationX = -6.dp.toPx()
        },
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        SharePanelView(
            state = SharePanelState(
                target = ShareTarget(
                    title = "The Matrix",
                    url = "https://app.trakt.tv/movies/the-matrix-1999",
                    source = "media",
                    type = MediaType.Movie.value,
                    image = ShareTarget.Image(MediaType.Movie, "the-matrix-1999".toSlugId()),
                ),
                url = "https://app.trakt.tv/movies/the-matrix-1999",
            ),
            modifier = Modifier.padding(24.dp),
        )
    }
}
