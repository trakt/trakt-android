package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayPersonGroup
import tv.trakt.trakt.core.today.stories.ui.TodayFaces
import tv.trakt.trakt.core.today.stories.ui.friendActionText
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.VerticalImageAspectRatio

private val TileChipSpacing = 8.dp
private val TileCorner = 18.dp
private val TitleTileFooterOffset = 2.dp
private val TileTitleSize = 13.sp
private val TileSubtitleSize = 11.sp
private val LineShape = RoundedCornerShape(100)

@Composable
internal fun TodayTitleTile(
    story: TodayTitleStory,
    isWatchedToo: Boolean,
    width: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onUserClick: (User) -> Unit = {},
) {
    val latest = story.actions.firstOrNull()
    val onlyUser = story.users.singleOrNull()

    VerticalMediaCard(
        title = story.media.title,
        imageUrl = story.media.images?.getPosterUrl(),
        width = width,
        more = false,
        watched = isWatchedToo,
        corner = TileCorner,
        chipSpacing = TileChipSpacing,
        onClick = onClick,
        onLongClick = onClick,
        cardContentAlignment = Alignment.TopEnd,
        cardContent = {
            TodayFaces(
                users = story.users,
                modifier = Modifier.onClick(enabled = onlyUser != null) {
                    onlyUser?.let(onUserClick)
                },
            )
        },
        chipContent = {
            TodayTileFooter(
                title = story.media.title,
                subtitle = when {
                    story.users.size > 1 -> {
                        stringResource(
                            R.string.text_today_friends_other,
                            story.users.size,
                        )
                    }
                    latest != null -> {
                        friendActionText(latest)
                    }
                    else -> {
                        ""
                    }
                },
                rating10 = story.averageRating,
                isAverageRating = story.isAverageRating,
                modifier = it
                    .padding(top = TitleTileFooterOffset)
                    .onClick(onClick = onClick),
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
    onUserClick: (User) -> Unit = {},
) {
    val latest = group.latest
    val titleCount = group.titleCount

    VerticalMediaCard(
        title = latest?.media?.title ?: group.user.displayName,
        imageUrl = latest?.media?.images?.getPosterUrl() ?: group.user.images?.avatar?.full,
        width = width,
        more = false,
        watched = isWatchedToo,
        corner = TileCorner,
        chipSpacing = TileChipSpacing,
        onClick = onClick,
        onLongClick = onClick,
        cardContentAlignment = Alignment.TopEnd,
        cardContent = {
            TodayFaces(
                users = persistentListOf(group.user),
                modifier = Modifier.onClick { onUserClick(group.user) },
            )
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
internal fun TodayTileSkeleton(
    width: Dp,
    isTitle: Boolean,
    modifier: Modifier = Modifier,
) {
    val color by rememberInfiniteTransition(label = "todayTileShimmer")
        .animateColor(
            initialValue = TraktTheme.colors.skeletonContainer,
            targetValue = TraktTheme.colors.skeletonShimmer,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "todayTileShimmerColor",
        )

    Column(
        verticalArrangement = spacedBy(TileChipSpacing),
        modifier = modifier.width(width),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(VerticalImageAspectRatio)
                .background(
                    color = color,
                    shape = RoundedCornerShape(TileCorner),
                ),
        )
        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.padding(top = if (isTitle) TitleTileFooterOffset else 0.dp),
        ) {
            Text(
                text = "",
                style = TraktTheme.typography.cardTitle.copy(fontSize = TileTitleSize),
                modifier = Modifier
                    .fillMaxWidth(0.66F)
                    .background(color, LineShape),
            )
            Text(
                text = "",
                style = TraktTheme.typography.cardSubtitle.copy(fontSize = TileSubtitleSize),
                modifier = Modifier
                    .fillMaxWidth(0.4F)
                    .background(color, LineShape),
            )
        }
    }
}

@Composable
private fun TodayTileFooter(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    rating10: Float? = null,
    isAverageRating: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.weight(1F),
        ) {
            Text(
                text = title,
                style = TraktTheme.typography.cardTitle.copy(fontSize = TileTitleSize),
                color = TraktTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = TraktTheme.typography.cardSubtitle.copy(fontSize = TileSubtitleSize),
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        rating10?.let {
            TodayStoryRating(
                rating10 = it,
                isAverage = isAverageRating,
            )
        }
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

@PreviewTraktLightDark
@Composable
private fun SkeletonPreview() {
    TraktThemePreview {
        Row(horizontalArrangement = spacedBy(16.dp)) {
            TodayTileSkeleton(
                width = 140.dp,
                isTitle = true,
            )
            TodayTileSkeleton(
                width = 140.dp,
                isTitle = false,
            )
        }
    }
}
