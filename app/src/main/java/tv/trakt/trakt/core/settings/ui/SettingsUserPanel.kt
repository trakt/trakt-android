package tv.trakt.trakt.core.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.core.settings.features.avatar.AvatarMenu
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.UserHeaderRow
import tv.trakt.trakt.ui.components.vip.VipChip
import tv.trakt.trakt.ui.components.vipBadgeColor
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun SettingsUserPanel(
    user: User,
    modifier: Modifier = Modifier,
    avatarLoading: Boolean = false,
    onClick: (() -> Unit)? = null,
    onUploadAvatar: (() -> Unit)? = null,
    onRemoveAvatar: (() -> Unit)? = null,
) {
    var avatarMenu by remember { mutableStateOf(false) }
    val avatarEditable = onUploadAvatar != null && onRemoveAvatar != null

    UserHeaderRow(
        user = user,
        avatarBadge = {
            if (avatarLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55F)),
                ) {
                    FilmProgressIndicator(
                        size = 24.dp,
                        color = Color.White,
                    )
                }
            }

            if (onUploadAvatar != null && onRemoveAvatar != null) {
                AvatarMenu(
                    expanded = avatarMenu,
                    onDismiss = { avatarMenu = false },
                    onUploadClick = onUploadAvatar,
                    onRemoveClick = onRemoveAvatar,
                )
            }
        },
        onAvatarClick = when {
            avatarEditable && !avatarLoading -> {
                { avatarMenu = true }
            }
            else -> {
                null
            }
        },
        trailing = {
            val badge = when {
                user.isDirector -> R.string.translated_value_job_director
                user.isAnyVip -> R.string.tag_text_vip
                else -> null
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                badge?.let {
                    VipChip(
                        text = stringResource(it).uppercase(),
                        icon = painterResource(R.drawable.ic_stars),
                        color = vipBadgeColor(user),
                        onClick = { onClick?.invoke() },
                    )
                }
                if (onClick != null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = TraktTheme.colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        modifier = modifier
            .shadow(
                elevation = TraktTheme.colors.shadowSmall,
                shape = DefaultCardShape,
                clip = true,
            )
            .background(TraktTheme.colors.panelCardContainer)
            .onClick(enabled = onClick != null) { onClick?.invoke() }
            .padding(16.dp),
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        SettingsUserPanel(
            user = PreviewData.user1,
            avatarLoading = true,
            onUploadAvatar = {},
            onRemoveAvatar = {},
        )
    }
}
