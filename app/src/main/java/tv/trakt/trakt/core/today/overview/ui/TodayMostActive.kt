package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.core.today.overview.model.TodayPersonGroup
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.usertier.AvatarVariant
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme

private val AvatarSize = 32.dp
private val RankWidth = 16.dp
private val BarHeight = 4.dp
private val BarShape = RoundedCornerShape(50)

@Composable
internal fun TodayMostActive(
    groups: ImmutableList<TodayPersonGroup>,
    modifier: Modifier = Modifier,
    onClick: (TodayPersonGroup) -> Unit = {},
) {
    val mostActions = groups.firstOrNull()?.actions?.size ?: 1

    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        groups.forEachIndexed { index, group ->
            TodayMostActiveRow(
                rank = index + 1,
                group = group,
                share = group.actions.size.toFloat() / mostActions,
                onClick = { onClick(group) },
            )
        }
    }
}

@Composable
private fun TodayMostActiveRow(
    rank: Int,
    group: TodayPersonGroup,
    share: Float,
    onClick: () -> Unit,
) {
    val count = group.actions.size

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onClick(onClick = onClick),
    ) {
        Text(
            text = rank.toString(),
            style = TraktTheme.typography.meta,
            color = TraktTheme.colors.textSecondary,
            modifier = Modifier.widthIn(min = RankWidth),
        )
        UserAvatar(
            user = group.user,
            variant = AvatarVariant.Thumb,
            modifier = Modifier.size(AvatarSize),
        )
        Column(
            verticalArrangement = spacedBy(6.dp),
            modifier = Modifier.weight(1F),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = group.user.displayName,
                    style = TraktTheme.typography.cardTitle,
                    color = TraktTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1F, fill = false),
                )
                Text(
                    text = when (count) {
                        1 -> stringResource(R.string.text_today_stories_one)
                        else -> stringResource(R.string.text_today_stories_other, count)
                    },
                    style = TraktTheme.typography.cardSubtitle,
                    color = TraktTheme.colors.textSecondary,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BarHeight)
                    .background(TraktTheme.colors.chipContainer, BarShape),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(share.coerceIn(0F, 1F))
                        .height(BarHeight)
                        .background(TraktTheme.colors.accent, BarShape),
                )
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        TodayMostActive(
            groups = persistentListOf(PreviewTodayPersonGroup, PreviewTodayPersonGroup.copy()),
        )
    }
}
