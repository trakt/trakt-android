package tv.trakt.trakt.core.lists.sections.watchlist.features.all.views

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.RecommendedBy
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme

private const val MAX_VISIBLE_AVATARS = 3
private const val AVATARS_FADE_IN_MILLIS = 150
private val AvatarSize = 19.dp
private val AvatarOffset = 10.dp

@Composable
private fun WatchlistSharedByAvatars(
    recommendedBy: RecommendedBy,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val avatars = remember(recommendedBy) { recommendedBy.users.take(MAX_VISIBLE_AVATARS) }
    val extraCount = recommendedBy.totalCount - avatars.size

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(4.dp),
        modifier = modifier.onClick(onClick = onClick),
    ) {
        Box {
            avatars.forEachIndexed { index, user ->
                UserAvatar(
                    user = user,
                    borderWidth = 1.dp,
                    ringEnabled = false,
                    modifier = Modifier
                        .zIndex((MAX_VISIBLE_AVATARS - index).toFloat())
                        .padding(start = AvatarOffset * index)
                        .size(AvatarSize),
                )
            }
        }

        if (extraCount > 0) {
            Text(
                text = "+$extraCount",
                style = TraktTheme.typography.meta.copy(fontSize = 12.sp),
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun WatchlistSharedByFooter(
    recommendedBy: RecommendedBy?,
    onSharedByClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = recommendedBy != null,
            enter = fadeIn(tween(AVATARS_FADE_IN_MILLIS)),
            exit = ExitTransition.None,
        ) {
            if (recommendedBy != null) {
                WatchlistSharedByAvatars(
                    recommendedBy = recommendedBy,
                    onClick = onSharedByClick,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        content()
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        WatchlistSharedByAvatars(
            recommendedBy = RecommendedBy(
                users = persistentListOf(PreviewData.user1, PreviewData.user1, PreviewData.user1),
                otherCount = 2,
            ),
        )
    }
}
