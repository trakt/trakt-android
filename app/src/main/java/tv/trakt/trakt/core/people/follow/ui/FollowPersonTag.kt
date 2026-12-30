package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
    loading: Boolean = false,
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
        loading = loading,
        onClick = { onFollowClick(!followed) },
        modifier = modifier,
    )
}

@Composable
internal fun FollowPersonTagSkeleton(
    followed: Boolean,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "followSkeletonTransition")
    val shimmerColor by infiniteTransition.animateColor(
        initialValue = TraktTheme.colors.skeletonContainer,
        targetValue = TraktTheme.colors.skeletonShimmer,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "followSkeletonColor",
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(shimmerColor),
    ) {
        // Invisible button, so the skeleton has its exact size in every language.
        FollowPersonTag(
            followed = followed,
            modifier = Modifier.alpha(0F),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Row(horizontalArrangement = spacedBy(12.dp)) {
            FollowPersonTag(followed = false)
            FollowPersonTag(followed = true)
            FollowPersonTag(followed = false, loading = true)
            FollowPersonTagSkeleton(followed = false)
        }
    }
}
