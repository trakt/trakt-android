package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayPersonGroup
import tv.trakt.trakt.core.today.stories.ui.TodayFaces
import tv.trakt.trakt.core.today.stories.ui.TodayRatingTag
import tv.trakt.trakt.core.today.stories.ui.friendActionText
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun TodayTitleTile(
    story: TodayTitleStory,
    isWatchedToo: Boolean,
    width: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val latest = story.actions.firstOrNull()

    VerticalMediaCard(
        title = story.media.title,
        imageUrl = story.media.images?.getPosterUrl(),
        width = width,
        more = false,
        watched = isWatchedToo,
        onClick = onClick,
        onLongClick = onClick,
        cardContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = SpaceBetween,
                modifier = Modifier.width(width - 12.dp),
            ) {
                TodayFaces(users = story.users)
                story.averageRating?.let {
                    TodayRatingTag(rating10 = it)
                }
            }
        },
        chipContent = {
            TodayTileFooter(
                title = story.media.title,
                subtitle = when {
                    story.users.size > 1 -> stringResource(
                        R.string.text_today_friends_other,
                        story.users.size,
                    )
                    latest != null -> friendActionText(latest)
                    else -> ""
                },
                modifier = it.onClick(onClick = onClick),
            )
        },
        modifier = modifier,
    )
}

@Composable
internal fun TodayPersonTile(
    group: TodayPersonGroup,
    isWatchedToo: Boolean,
    width: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val latest = group.latest
    val titleCount = group.titleCount

    VerticalMediaCard(
        title = latest?.media?.title ?: group.user.displayName,
        imageUrl = latest?.media?.images?.getPosterUrl() ?: group.user.images?.avatar?.full,
        width = width,
        more = false,
        watched = isWatchedToo,
        onClick = onClick,
        onLongClick = onClick,
        cardContent = {
            TodayFaces(users = persistentListOf(group.user))
        },
        chipContent = {
            TodayTileFooter(
                title = group.user.displayName,
                subtitle = when (titleCount) {
                    1 -> stringResource(R.string.text_today_titles_one)
                    else -> stringResource(R.string.text_today_titles_other, titleCount)
                },
                modifier = it.onClick(onClick = onClick),
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun TodayTileFooter(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = spacedBy(1.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = TraktTheme.typography.cardTitle,
            color = TraktTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = TraktTheme.typography.cardSubtitle,
            color = TraktTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Row(horizontalArrangement = spacedBy(16.dp)) {
            TodayTitleTile(
                story = PreviewTodayStory,
                isWatchedToo = true,
                width = 140.dp,
            )
            TodayPersonTile(
                group = PreviewTodayPersonGroup,
                isWatchedToo = false,
                width = 140.dp,
            )
        }
    }
}
