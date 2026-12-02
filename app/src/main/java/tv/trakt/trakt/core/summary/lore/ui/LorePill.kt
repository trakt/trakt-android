package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val PillPadding = PaddingValues(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
private val PillIconSize = 14.dp

@Composable
internal fun LorePill(
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(6.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(100))
            .background(TraktTheme.colors.chipContainer)
            .onClick(onClick = onClick)
            .padding(PillPadding),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_book),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(PillIconSize),
        )

        Text(
            text = stringResource(R.string.button_text_before_you_watch),
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.meta.copy(fontSize = 12.sp, fontWeight = W600),
            maxLines = 1,
        )

        if (label != null) {
            Text(
                text = label,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.meta.copy(fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        LorePill(
            label = "2 earlier films",
            onClick = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun NoLabelPreview() {
    TraktThemePreview {
        LorePill(
            label = null,
            onClick = {},
        )
    }
}
