package tv.trakt.trakt.core.people.follow.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.ui.theme.TraktTheme

internal val OutlinePillHeight = 28.dp
private val OutlinePillIconSize = 12.dp
internal const val OUTLINE_ALPHA = 0.24F

@Composable
internal fun OutlinePillButton(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    loading: Boolean = false,
    onClick: () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(6.dp),
        modifier = modifier
            .height(OutlinePillHeight)
            .clip(CircleShape)
            .border(1.dp, TraktTheme.colors.textPrimary.copy(alpha = OUTLINE_ALPHA), CircleShape)
            .onClick(enabled = !loading, indication = true, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        if (loading) {
            FilmProgressIndicator(size = OutlinePillIconSize)
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier.size(OutlinePillIconSize),
            )
        }
        Text(
            text = text,
            style = TraktTheme.typography.buttonTertiary,
            color = TraktTheme.colors.textPrimary,
            maxLines = 1,
        )
    }
}
