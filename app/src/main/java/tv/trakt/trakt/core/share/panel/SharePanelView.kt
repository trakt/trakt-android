package tv.trakt.trakt.core.share.panel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.toSlugId
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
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
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        TraktHeader(
            title = stringResource(R.string.header_share_sheet_share),
            subtitle = state.target.title,
        )

        Column {
            ShareRow(
                icon = R.drawable.ic_whatsapp,
                text = stringResource(R.string.button_text_share_whatsapp),
                enabled = enabled,
                onClick = onWhatsAppClick,
            )
            ShareRow(
                icon = R.drawable.ic_telegram,
                text = stringResource(R.string.button_text_share_telegram),
                enabled = enabled,
                onClick = onTelegramClick,
            )
            ShareRow(
                icon = R.drawable.ic_link,
                text = stringResource(R.string.button_text_copy_link),
                enabled = enabled,
                onClick = onCopyLinkClick,
            )
            if (state.target.image != null) {
                ShareRow(
                    icon = R.drawable.ic_image,
                    text = stringResource(R.string.button_text_media_share_type_image),
                    onClick = onImageClick,
                )
            }
            ShareRow(
                icon = R.drawable.ic_share,
                text = stringResource(R.string.button_text_share_via),
                enabled = enabled,
                onClick = onShareViaClick,
            )
        }
    }
}

@Composable
private fun ShareRow(
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onClick(
                enabled = enabled,
                onClick = onClick,
            ),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = text,
            style = TraktTheme.typography.buttonPrimary,
            color = TraktTheme.colors.textPrimary,
            maxLines = 1,
            overflow = Ellipsis,
        )
    }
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
