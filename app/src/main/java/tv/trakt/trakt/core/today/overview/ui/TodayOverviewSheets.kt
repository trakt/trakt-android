package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.today.model.TodayFriendAction
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayPersonGroup
import tv.trakt.trakt.core.today.stories.ui.TodayCommentBubble
import tv.trakt.trakt.core.today.stories.ui.TodayFaces
import tv.trakt.trakt.core.today.stories.ui.TodayMilestoneChip
import tv.trakt.trakt.core.today.stories.ui.TodayRatingTag
import tv.trakt.trakt.core.today.stories.ui.friendActionLabel
import tv.trakt.trakt.core.today.stories.ui.friendActionTime
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.components.usertier.AvatarVariant
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme

private const val POSTER_RATIO = 2F / 3F
private const val MAX_GENRES = 3
private const val BACKDROP_ALPHA = 0.4F

private val HeaderShape = RoundedCornerShape(16.dp)
private val PosterShape = RoundedCornerShape(8.dp)
private val HeaderPosterWidth = 56.dp
private val RowPosterWidth = 40.dp
private val AvatarSize = 40.dp
private val HeaderAvatarSize = 56.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayTitleSheet(
    story: TodayTitleStory?,
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    onMediaClick: (TodayMedia) -> Unit,
    onPlayClick: (TodayTitleStory) -> Unit,
    onDismiss: () -> Unit,
) {
    if (story == null) return

    val sheetScope = rememberCoroutineScope()
    val hideThen: (() -> Unit) -> Unit = { action ->
        sheetScope
            .launch { state.hide() }
            .invokeOnCompletion {
                if (!state.isVisible) {
                    onDismiss()
                    action()
                }
            }
    }

    TraktBottomSheet(
        sheetState = state,
        contentWindowInsets = { WindowInsets() },
        onDismiss = onDismiss,
    ) {
        TodayTitleSheetView(
            story = story,
            onHeaderClick = { hideThen { onMediaClick(story.media) } },
            onPlayClick = { hideThen { onPlayClick(story) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayPersonSheet(
    group: TodayPersonGroup?,
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    onUserClick: (User) -> Unit,
    onMediaClick: (TodayMedia) -> Unit,
    onDismiss: () -> Unit,
) {
    if (group == null) return

    val sheetScope = rememberCoroutineScope()
    val hideThen: (() -> Unit) -> Unit = { action ->
        sheetScope
            .launch { state.hide() }
            .invokeOnCompletion {
                if (!state.isVisible) {
                    onDismiss()
                    action()
                }
            }
    }

    TraktBottomSheet(
        sheetState = state,
        contentWindowInsets = { WindowInsets() },
        onDismiss = onDismiss,
    ) {
        TodayPersonSheetView(
            group = group,
            onHeaderClick = { hideThen { onUserClick(group.user) } },
            onMediaClick = { media -> hideThen { onMediaClick(media) } },
        )
    }
}

@Composable
private fun TodayTitleSheetView(
    story: TodayTitleStory,
    modifier: Modifier = Modifier,
    onHeaderClick: () -> Unit = {},
    onPlayClick: () -> Unit = {},
) {
    TodaySheetColumn(modifier = modifier) {
        TodaySheetHeader(
            coverUrl = story.media.images?.getFanartUrl(Images.Size.MEDIUM),
            title = story.media.title,
            meta = mediaMeta(story.media),
            onClick = onHeaderClick,
            lead = { TodaySheetPoster(url = story.media.images?.getPosterUrl(), width = HeaderPosterWidth) },
            badges = {
                TodayFaces(users = story.users)
                story.averageRating?.let { TodayRatingTag(rating10 = it) }
                story.milestone?.let { TodayMilestoneChip(milestone = it) }
            },
        )

        story.actions.forEach { action ->
            TodayActionRow(
                title = action.user.displayName,
                action = action,
                lead = {
                    UserAvatar(
                        user = action.user,
                        variant = AvatarVariant.Thumb,
                        modifier = Modifier.size(AvatarSize),
                    )
                },
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(TraktTheme.colors.dialogOnContainer, HeaderShape)
                .onClick(onClick = onPlayClick)
                .padding(
                    start = 16.dp,
                    end = 10.dp,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
        ) {
            Text(
                text = stringResource(R.string.button_text_play_story),
                style = TraktTheme.typography.buttonTertiary,
                color = TraktTheme.colors.textPrimary,
            )
            Icon(
                painter = painterResource(R.drawable.ic_play_round),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun TodayPersonSheetView(
    group: TodayPersonGroup,
    modifier: Modifier = Modifier,
    onHeaderClick: () -> Unit = {},
    onMediaClick: (TodayMedia) -> Unit = {},
) {
    val count = group.actions.size

    TodaySheetColumn(modifier = modifier) {
        TodaySheetHeader(
            coverUrl = group.latest?.media?.images?.getFanartUrl(Images.Size.MEDIUM),
            title = group.user.displayName,
            meta = when (count) {
                1 -> stringResource(R.string.text_today_stories_one)
                else -> stringResource(R.string.text_today_stories_other, count)
            },
            onClick = onHeaderClick,
            lead = {
                UserAvatar(
                    user = group.user,
                    modifier = Modifier.size(HeaderAvatarSize),
                )
            },
        )

        group.actions.forEach { entry ->
            TodayActionRow(
                title = entry.media.title,
                action = entry.action,
                lead = {
                    TodaySheetPoster(
                        url = entry.media.images?.getPosterUrl(),
                        width = RowPosterWidth,
                        modifier = Modifier.onClick { onMediaClick(entry.media) },
                    )
                },
            )
        }
    }
}

@Composable
private fun TodaySheetColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = spacedBy(20.dp),
        modifier = modifier
            .verticalScroll(
                state = rememberScrollState(),
                overscrollEffect = null,
            )
            .padding(horizontal = 24.dp)
            .padding(top = 8.dp, bottom = 24.dp)
            .navigationBarsPadding(),
    ) {
        content()
    }
}

@Composable
private fun TodaySheetHeader(
    coverUrl: String?,
    title: String,
    meta: String,
    onClick: () -> Unit,
    lead: @Composable () -> Unit,
    badges: (@Composable () -> Unit)? = null,
) {
    val container = TraktTheme.colors.dialogOnContainer

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HeaderShape)
            .background(container)
            .onClick(onClick = onClick),
    ) {
        AsyncImage(
            model = coverUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(BACKDROP_ALPHA),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0F to container,
                        1F to container.copy(alpha = 0.3F),
                    ),
                ),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            lead()
            Column(
                verticalArrangement = spacedBy(4.dp),
                modifier = Modifier.weight(1F),
            ) {
                Text(
                    text = title,
                    style = TraktTheme.typography.heading6,
                    color = TraktTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta,
                    style = TraktTheme.typography.cardSubtitle,
                    color = TraktTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                badges?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        it()
                    }
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun TodayActionRow(
    title: String,
    action: TodayFriendAction,
    lead: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        lead()
        Column(
            verticalArrangement = spacedBy(8.dp),
            modifier = Modifier.weight(1F),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(8.dp),
            ) {
                Column(
                    verticalArrangement = spacedBy(1.dp),
                    modifier = Modifier.weight(1F),
                ) {
                    Text(
                        text = title,
                        style = TraktTheme.typography.cardTitle,
                        color = TraktTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = friendActionLabel(action),
                        style = TraktTheme.typography.cardSubtitle,
                        color = TraktTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = friendActionTime(action.activityAt),
                        style = TraktTheme.typography.cardSubtitle,
                        color = TraktTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                action.rating?.let {
                    TodayRatingTag(rating10 = it.toFloat())
                }
            }
            action.comment?.let {
                TodayCommentBubble(comment = it)
            }
        }
    }
}

@Composable
private fun TodaySheetPoster(
    url: String?,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .width(width)
            .aspectRatio(POSTER_RATIO)
            .clip(PosterShape)
            .background(TraktTheme.colors.placeholderContainer),
    )
}

@Composable
private fun mediaMeta(media: TodayMedia): String {
    val genres = media.genres
        .take(MAX_GENRES)
        .map { stringResource(it.displayStringRes) }

    return (listOfNotNull(media.year?.toString()) + genres).joinToString(" · ")
}

@PreviewTraktLightDark
@Composable
private fun TitlePreview() {
    TraktThemePreview {
        TodayTitleSheetView(story = PreviewTodayStory)
    }
}

@PreviewTraktLightDark
@Composable
private fun PersonPreview() {
    TraktThemePreview {
        TodayPersonSheetView(group = PreviewTodayPersonGroup)
    }
}
