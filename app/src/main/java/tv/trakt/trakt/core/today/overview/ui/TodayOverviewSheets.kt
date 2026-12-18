package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.home.sections.activity.views.ActivityItemRating
import tv.trakt.trakt.core.today.model.TodayFriendAction
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayPersonGroup
import tv.trakt.trakt.core.today.stories.ui.TodayCommentBubble
import tv.trakt.trakt.core.today.stories.ui.TodayFaces
import tv.trakt.trakt.core.today.stories.ui.TodayMilestoneChip
import tv.trakt.trakt.core.today.stories.ui.friendActionLabel
import tv.trakt.trakt.core.today.stories.ui.friendActionTime
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.components.usertier.AvatarVariant
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme

private const val POSTER_RATIO = 2F / 3F
private const val MAX_GENRES = 2
private const val BACKDROP_ALPHA = 0.15F

private val BackdropHeight = 168.dp
private val PanelShape = RoundedCornerShape(20.dp)
private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0F) })
private val HandleShape = RoundedCornerShape(100)
private val PosterShape = RoundedCornerShape(12.dp)
private val HeaderPosterWidth = 80.dp
private val RowPosterWidth = 52.dp
private val AvatarSize = 52.dp
private val HeaderAvatarSize = 56.dp
private val PlayButtonHeight = 40.dp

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
    onCommentClick: (FollowingActivity.Detail.Comment) -> Unit,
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
        handle = false,
        onDismiss = onDismiss,
    ) {
        TodayTitleSheetView(
            story = story,
            onHeaderClick = { hideThen { onMediaClick(story.media) } },
            onPlayClick = { hideThen { onPlayClick(story) } },
            onCommentClick = onCommentClick,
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
    onCommentClick: (FollowingActivity.Detail.Comment) -> Unit,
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
        handle = false,
        onDismiss = onDismiss,
    ) {
        TodayPersonSheetView(
            group = group,
            onHeaderClick = { hideThen { onUserClick(group.user) } },
            onMediaClick = { media -> hideThen { onMediaClick(media) } },
            onCommentClick = onCommentClick,
        )
    }
}

@Composable
private fun TodayTitleSheetView(
    story: TodayTitleStory,
    modifier: Modifier = Modifier,
    onHeaderClick: () -> Unit = {},
    onPlayClick: () -> Unit = {},
    onCommentClick: (FollowingActivity.Detail.Comment) -> Unit = {},
) {
    TodaySheetColumn(
        backdropUrl = story.media.images?.getFanartUrl(Images.Size.Medium),
        modifier = modifier,
    ) {
        TodaySheetHeader(
            title = story.media.title,
            meta = mediaMeta(story.media),
            onClick = onHeaderClick,
            lead = {
                TodaySheetPoster(
                    url = story.media.images?.getPosterUrl(),
                    width = HeaderPosterWidth,
                    shadow = TraktTheme.colors.shadowLarge,
                )
            },
            badges = {
                TodayFaces(users = story.users)
                Spacer(modifier = Modifier.weight(1F))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = spacedBy(12.dp),
                ) {
                    story.averageRating?.let {
                        TodayStoryRating(
                            rating10 = it,
                            isAverage = story.isAverageRating,
                        )
                    }
                    story.milestone?.let {
                        TodayMilestoneChip(milestone = it)
                    }
                }
            },
        )

        TodayPanels {
            story.actions.forEach { action ->
                TodayActionPanel(
                    title = action.user.displayName,
                    action = action,
                    footerPadding = 1.dp,
                    onCommentClick = onCommentClick,
                    lead = {
                        UserAvatar(
                            user = action.user,
                            variant = AvatarVariant.Thumb,
                            modifier = Modifier.size(AvatarSize),
                        )
                    },
                )
            }
        }

        PrimaryButton(
            text = stringResource(R.string.button_text_play_story),
            icon = painterResource(R.drawable.ic_play),
            iconSize = 14.dp,
            iconSpace = 6.dp,
            height = PlayButtonHeight,
            contentPadding = 20.dp,
            textStyle = TraktTheme.typography.buttonTertiary,
            border = BorderStroke(1.dp, TraktTheme.colors.chipContainer),
            containerColor = Color.Transparent,
            contentColor = TraktTheme.colors.textPrimary,
            onClick = onPlayClick,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun TodayPersonSheetView(
    group: TodayPersonGroup,
    modifier: Modifier = Modifier,
    onHeaderClick: () -> Unit = {},
    onMediaClick: (TodayMedia) -> Unit = {},
    onCommentClick: (FollowingActivity.Detail.Comment) -> Unit = {},
) {
    val count = group.actions.size

    TodaySheetColumn(
        backdropUrl = group.latest?.media?.images?.getFanartUrl(Images.Size.Medium),
        modifier = modifier,
    ) {
        TodaySheetHeader(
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

        TodayPanels {
            group.actions.forEach { entry ->
                TodayActionPanel(
                    title = entry.media.title,
                    action = entry.action,
                    onCommentClick = onCommentClick,
                    padding = PaddingValues(
                        start = 7.dp,
                        top = 7.dp,
                        end = 16.dp,
                        bottom = 7.dp,
                    ),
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
}

@Composable
private fun TodaySheetColumn(
    backdropUrl: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val container = TraktTheme.colors.dialogContainer

    Box(
        modifier = modifier.verticalScroll(
            state = rememberScrollState(),
            overscrollEffect = null,
        ),
    ) {
        AsyncImage(
            model = backdropUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = GrayscaleFilter,
            modifier = Modifier
                .fillMaxWidth()
                .height(BackdropHeight)
                .alpha(BACKDROP_ALPHA),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BackdropHeight)
                .background(
                    Brush.verticalGradient(
                        0F to container.copy(alpha = 0F),
                        1F to container,
                    ),
                ),
        )

        Column(
            verticalArrangement = spacedBy(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(36.dp, 4.dp)
                    .background(TraktTheme.colors.dialogContent, HandleShape),
            )
            content()
        }
    }
}

@Composable
private fun TodaySheetHeader(
    title: String,
    meta: String,
    onClick: () -> Unit,
    lead: @Composable () -> Unit,
    badges: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onClick(onClick = onClick),
    ) {
        lead()
        Column(
            verticalArrangement = spacedBy(2.dp),
            modifier = Modifier.weight(1F),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = TraktTheme.typography.heading5,
                    color = TraktTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1F, fill = false),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = TraktTheme.colors.textPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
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
                    horizontalArrangement = spacedBy(8.dp),
                    modifier = Modifier.padding(top = 16.dp),
                ) {
                    it()
                }
            }
        }
    }
}

@Composable
private fun TodayPanels(content: @Composable () -> Unit) {
    Column(verticalArrangement = spacedBy(10.dp)) {
        content()
    }
}

@Composable
private fun TodayActionPanel(
    title: String,
    action: TodayFriendAction,
    padding: PaddingValues = PaddingValues(
        start = 12.dp,
        top = 12.dp,
        end = 16.dp,
        bottom = 12.dp,
    ),
    footerPadding: Dp = 14.dp,
    onCommentClick: (FollowingActivity.Detail.Comment) -> Unit,
    lead: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, PanelShape)
            .background(TraktTheme.colors.dialogOnContainer, PanelShape)
            .padding(padding),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
        ) {
            lead()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(8.dp),
                modifier = Modifier.weight(1F),
            ) {
                Column(
                    verticalArrangement = spacedBy(1.dp),
                    modifier = Modifier.weight(1F),
                ) {
                    Text(
                        text = title,
                        style = TraktTheme.typography.cardTitle.copy(
                            fontSize = 15.sp,
                        ),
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
                        modifier = Modifier.padding(top = footerPadding),
                    )
                }
                action.rating?.let {
                    ActivityItemRating(rating10 = it.toFloat())
                }
            }
        }
        action.comment?.let {
            TodayCommentBubble(
                comment = it,
                onClick = { onCommentClick(it) },
            )
        }
    }
}

@Composable
private fun TodaySheetPoster(
    modifier: Modifier = Modifier,
    url: String?,
    width: Dp,
    shadow: Dp = 0.dp,
) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .width(width)
            .aspectRatio(POSTER_RATIO)
            .shadow(shadow, PosterShape)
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
