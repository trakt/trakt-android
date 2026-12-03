package tv.trakt.trakt.core.summary.lore.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val ButtonShape = RoundedCornerShape(percent = 50)
private val ButtonPadding = PaddingValues(
    start = 15.dp,
    end = 8.dp,
    top = 7.dp,
    bottom = 7.dp,
)
private val ButtonMinHeight = 38.dp
private val ButtonIconSize = 18.dp
private val ChevronIconSize = 16.dp

@Composable
internal fun LoreButton(
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.button_text_before_you_watch),
    @DrawableRes icon: Int = R.drawable.ic_book,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(11.dp),
        modifier = modifier
            .heightIn(min = ButtonMinHeight)
            .clip(ButtonShape)
            .border(
                border = BorderStroke(1.dp, TraktTheme.colors.chipContainer),
                shape = ButtonShape,
            )
            .onClick(onClick = onClick)
            .padding(ButtonPadding),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(ButtonIconSize),
        )

        Column(
            verticalArrangement = spacedBy(1.dp),
        ) {
            Text(
                text = title,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.buttonTertiary,
                maxLines = 1,
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.buttonTertiary.copy(
                        fontSize = 11.sp,
                        fontWeight = W500,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = TraktTheme.colors.textSecondary,
            modifier = Modifier.size(ChevronIconSize),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        LoreButton(
            subtitle = "2 earlier films",
            onClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun NoSubtitlePreview() {
    TraktThemePreview {
        LoreButton(
            subtitle = null,
            onClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
