package tv.trakt.trakt.core.today.stories.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.today.model.FollowingActivity.Detail
import tv.trakt.trakt.common.core.today.model.FollowingActivity.Target
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.relativePastDateString
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.today.model.TodayFriendAction
import tv.trakt.trakt.core.today.model.TodayMilestone
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.usertier.AvatarVariant
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val MAX_FACES = 5

private val AvatarSize = 52.dp
private val FaceSize = 36.dp
private val FaceOverlap = 14.dp
private val FaceCutoutGap = 2.dp
private val InlineStarSize = 14.dp

@Composable
internal fun TodayFriendFooter(
    action: TodayFriendAction,
    modifier: Modifier = Modifier,
    onUserClick: (User) -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        UserAvatar(
            user = action.user,
            borderColor = TraktTheme.colors.accent,
            modifier = Modifier
                .size(AvatarSize)
                .onClick { onUserClick(action.user) },
        )

        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.weight(1F),
        ) {
            Text(
                text = action.user.displayName,
                style = TraktTheme.typography.cardTitle.copy(
                    fontSize = 14.sp,
                ),
                color = TraktTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            var isLabelWrapped by remember { mutableStateOf(false) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(4.dp),
            ) {
                Text(
                    text = friendActionLabel(action),
                    style = TraktTheme.typography.cardTitle.copy(
                        fontSize = 14.sp,
                    ),
                    color = TraktTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = {
                        isLabelWrapped = it.lineCount > 1
                    },
                    modifier = Modifier.weight(1F, fill = false),
                )

                action.rating?.let {
                    if (action.episode != null || action.season != null) {
                        Text(
                            text = "•",
                            style = TraktTheme.typography.cardTitle,
                            color = TraktTheme.colors.textSecondary,
                            modifier = Modifier.alpha(if (isLabelWrapped) 0F else 1F),
                        )
                    }
                    TodayInlineRating(rating10 = it.toFloat())
                }
            }
            Text(
                text = friendActionTime(action.activityAt),
                style = TraktTheme.typography.cardSubtitle,
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        action.milestone?.let {
            TodayMilestoneChip(milestone = it)
        }
    }
}

@Composable
internal fun TodayFaces(
    users: ImmutableList<User>,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = spacedBy(-FaceOverlap),
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        users.take(MAX_FACES).forEach { user ->
            UserAvatar(
                user = user,
                variant = AvatarVariant.Thumb,
                ringGap = false,
                modifier = Modifier
                    .size(FaceSize)
                    .faceCutout(),
            )
        }
    }
}

private fun Modifier.faceCutout(): Modifier =
    drawWithContent {
        drawCircle(
            color = Color.Black,
            radius = size.minDimension / 2 + FaceCutoutGap.toPx(),
            blendMode = BlendMode.Clear,
        )
        drawContent()
    }

@Composable
private fun TodayInlineRating(rating10: Float) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(1.5.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_star_trakt_on),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(InlineStarSize),
        )

        Text(
            text = starsText(rating10),
            style = TraktTheme.typography.cardTitle.copy(
                fontSize = 14.sp,
            ),
            color = TraktTheme.colors.textPrimary,
            maxLines = 1,
        )
    }
}

private fun starsText(rating10: Float): String {
    return "%.1f"
        .format(Locale.US, rating10 / 2F)
        .removeSuffix(".0")
}

@Composable
internal fun friendActionLabel(action: TodayFriendAction): String {
    val item = friendItemLabel(action)

    return when (val detail = action.detail) {
        Detail.Watch -> {
            when {
                action.episodeCount > 1 -> {
                    stringResource(
                        R.string.text_today_watched_episodes,
                        action.episodeCount,
                    )
                }
                action.rating != null && item != null -> {
                    stringResource(
                        R.string.text_today_watched_rated_episode,
                        item,
                    )
                }
                action.rating != null -> {
                    stringResource(R.string.text_today_watched_rated)
                }
                item != null -> {
                    stringResource(R.string.text_today_watched_episode, item)
                }
                else -> {
                    stringResource(R.string.text_today_watched)
                }
            }
        }

        is Detail.Rating -> {
            when (item) {
                null -> stringResource(R.string.text_today_rated)
                else -> stringResource(R.string.text_today_rated_item, item)
            }
        }

        is Detail.Comment -> {
            when {
                detail.isReview -> stringResource(R.string.text_today_reviewed)
                item != null -> stringResource(R.string.text_today_commented_item, item)
                else -> stringResource(R.string.text_today_commented)
            }
        }
    }
}

@Composable
private fun friendItemLabel(action: TodayFriendAction): String? {
    action.episode?.let {
        return stringResource(R.string.episode_footer_season_episode, it.season, it.number)
    }
    action.season?.let {
        return stringResource(R.string.text_season_number, it.number)
    }
    return null
}

/** The action label with its time, as one line. */
@Composable
internal fun friendActionText(action: TodayFriendAction): String {
    val time = friendActionTime(action.activityAt)
    val item = friendItemLabel(action)

    return when (val detail = action.detail) {
        Detail.Watch -> {
            when {
                action.episodeCount > 1 -> {
                    stringResource(
                        R.string.text_today_watched_episodes_at,
                        action.episodeCount,
                        time,
                    )
                }
                action.rating != null && action.episode != null && item != null -> {
                    stringResource(
                        R.string.text_today_watched_rated_episode_at,
                        item,
                        time,
                    )
                }
                action.rating != null -> {
                    stringResource(R.string.text_today_watched_rated_at, time)
                }
                action.episode != null && item != null -> {
                    stringResource(
                        R.string.text_today_watched_episode_at,
                        item,
                        time,
                    )
                }
                else -> {
                    stringResource(R.string.text_today_watched_at, time)
                }
            }
        }

        is Detail.Rating -> {
            when (item) {
                null -> stringResource(R.string.text_today_rated_at, time)
                else -> stringResource(R.string.text_today_rated_item_at, item, time)
            }
        }

        is Detail.Comment -> {
            when {
                detail.isReview -> stringResource(R.string.text_today_reviewed_at, time)
                item != null -> stringResource(R.string.text_today_commented_item_at, item, time)
                else -> stringResource(R.string.text_today_commented_at, time)
            }
        }
    }
}

/** Clock time for today, prefixed with the relative day otherwise. */
@Composable
internal fun friendActionTime(activityAt: Instant): String {
    val local = activityAt.toLocal()
    val time = local.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

    if (local.toLocalDate() == nowLocalDay()) return time

    return stringResource(
        R.string.text_today_day_time,
        local.relativePastDateString(),
        time,
    )
}

private val previewUser = PreviewData.user1.copy(
    images = User.Images(
        avatar = User.Image(full = "https://example.com/avatar.jpg"),
    ),
)

private fun previewAction(
    target: Target = Target.ShowTarget(PreviewData.show1),
    detail: Detail = Detail.Watch,
    episodeCount: Int = 0,
    milestone: TodayMilestone? = null,
    activityAt: Instant = nowUtcInstant(),
    watchRating: Int? = null,
): TodayFriendAction {
    return TodayFriendAction(
        key = "preview",
        user = previewUser,
        activityAt = activityAt,
        target = target,
        detail = detail,
        episodeCount = episodeCount,
        milestone = milestone,
        watchRating = watchRating,
    )
}

private val previewComment = Detail.Comment(
    id = 1,
    text = "Loved it",
    gifUrl = null,
    isSpoiler = false,
    isReview = false,
    likeCount = 0,
    replyCount = 0,
)

@Composable
private fun PreviewColumn(content: @Composable () -> Unit) {
    TraktTheme {
        Column(
            verticalArrangement = spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            content()
        }
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF131517,
    widthDp = 360,
)
@Composable
private fun WatchPreview() {
    PreviewColumn {
        TodayFriendFooter(
            action = previewAction(
                target = Target.MovieTarget(PreviewData.movie1),
            ),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                episodeCount = 1,
            ),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                episodeCount = 4,
            ),
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF131517,
    widthDp = 360,
)
@Composable
private fun MilestonePreview() {
    PreviewColumn {
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                episodeCount = 1,
                milestone = TodayMilestone(TodayMilestone.Type.SeriesStart, season = 1),
            ),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                episodeCount = 8,
                milestone = TodayMilestone(TodayMilestone.Type.SeasonEnd, season = 2),
            ),
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF131517,
    widthDp = 350,
)
@Composable
private fun LongLabelMilestonePreview() {
    PreviewColumn {
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                episodeCount = 1,
                watchRating = 8,
                milestone = TodayMilestone(TodayMilestone.Type.SeasonEnd, season = 2),
            ),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                detail = previewComment,
                milestone = TodayMilestone(TodayMilestone.Type.SeasonEnd, season = 2),
            ),
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF131517,
    widthDp = 360,
)
@Composable
private fun RatingAndCommentPreview() {
    PreviewColumn {
        TodayFriendFooter(
            action = previewAction(detail = Detail.Rating(rating = 8)),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.SeasonTarget(PreviewData.show1, PreviewData.season1),
                detail = Detail.Rating(rating = 6),
            ),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                detail = previewComment,
            ),
        )
        TodayFriendFooter(
            action = previewAction(detail = previewComment.copy(isReview = true)),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.MovieTarget(PreviewData.movie1),
                watchRating = 9,
            ),
        )
        TodayFriendFooter(
            action = previewAction(
                target = Target.EpisodeTarget(PreviewData.show1, PreviewData.episode1),
                episodeCount = 1,
                watchRating = 7,
            ),
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF131517,
    widthDp = 360,
)
@Composable
private fun TimePreview() {
    PreviewColumn {
        TodayFriendFooter(
            action = previewAction(
                activityAt = nowUtcInstant().minus(1, ChronoUnit.DAYS),
            ),
        )
        TodayFriendFooter(
            action = previewAction().copy(
                user = PreviewData.user1.copy(
                    name = "A friend with a very long display name that does not fit",
                ),
            ),
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun FacesPreview() {
    PreviewColumn {
        TodayFaces(users = persistentListOf(previewUser))
        TodayFaces(users = persistentListOf(previewUser, PreviewData.user1, previewUser))
        TodayFaces(users = List(8) { previewUser }.toImmutableList())
    }
}
