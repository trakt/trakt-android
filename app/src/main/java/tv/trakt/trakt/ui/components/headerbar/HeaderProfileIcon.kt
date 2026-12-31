package tv.trakt.trakt.ui.components.headerbar

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme

private val borderWidth = 2.dp

@Immutable
internal data class HeaderProfile(
    val user: User?,
    val selected: Boolean,
    val onClick: () -> Unit,
)

internal val LocalHeaderProfile = compositionLocalOf<HeaderProfile?> { null }

@Composable
internal fun HeaderProfileIcon(
    profile: HeaderProfile,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val accent = TraktTheme.colors.accent
    val borderColor = when {
        profile.selected -> accent
        profile.user?.isAnyVip == true -> TraktTheme.colors.vipAccent
        else -> Color.White
    }
    val iconModifier = modifier
        .size(size)
        .onClick(
            enabled = !profile.selected,
            onClick = profile.onClick,
        )

    if (profile.user != null) {
        UserAvatar(
            user = profile.user,
            borderWidth = borderWidth,
            borderColor = borderColor,
            ringGap = false,
            ringColor = if (profile.selected) accent else null,
            modifier = iconModifier,
        )
    } else {
        Image(
            painter = painterResource(R.drawable.ic_person_placeholder),
            contentDescription = null,
            modifier = iconModifier
                .border(borderWidth, borderColor, CircleShape)
                .clip(CircleShape),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            listOf(
                HeaderProfile(user = PreviewData.user1, selected = false, onClick = {}),
                HeaderProfile(user = PreviewData.user1, selected = true, onClick = {}),
                HeaderProfile(user = null, selected = false, onClick = {}),
            ).forEach {
                HeaderProfileIcon(profile = it, size = 36.dp)
            }
        }
    }
}
