package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun FollowPersonTag(
    followed: Boolean,
    modifier: Modifier = Modifier,
    onFollowClick: (followed: Boolean) -> Unit = {},
) {
    OutlinePillButton(
        text = stringResource(
            when {
                followed -> R.string.button_text_following
                else -> R.string.button_text_follow
            },
        ),
        iconRes = when {
            followed -> R.drawable.ic_check
            else -> R.drawable.ic_plus
        },
        iconTint = when {
            followed -> TraktTheme.colors.accent
            else -> TraktTheme.colors.textPrimary
        },
        onClick = { onFollowClick(!followed) },
        modifier = modifier,
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Row(horizontalArrangement = spacedBy(12.dp)) {
            FollowPersonTag(followed = false)
            FollowPersonTag(followed = true)
        }
    }
}
