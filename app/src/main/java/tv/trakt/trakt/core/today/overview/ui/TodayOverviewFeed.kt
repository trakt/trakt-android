package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.helpers.extensions.relativePastDateString
import tv.trakt.trakt.common.helpers.extensions.rememberAppLocale
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.home.sections.activity.features.all.views.AllActivityUserChip
import tv.trakt.trakt.core.home.sections.activity.views.ActivityItemRating
import tv.trakt.trakt.core.today.overview.model.TodayDayPart
import tv.trakt.trakt.core.today.overview.model.TodayFeedSection
import tv.trakt.trakt.core.today.overview.model.TodayPersonAction
import tv.trakt.trakt.core.today.stories.ui.TodayCommentBubble
import tv.trakt.trakt.core.today.stories.ui.TodayMilestoneChip
import tv.trakt.trakt.core.today.stories.ui.friendActionLabel
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.PanelMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme
import java.time.Instant
import java.time.LocalDate
import java.time.format.TextStyle

// Height of AllActivityUserChip, so the milestone chip lines up with the user pill.
private val UserChipHeight = 26.dp

@Composable
internal fun TodayFeedSectionHeading(
    section: TodayFeedSection,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val locale = rememberAppLocale()
    val part = stringResource(
        when (section.part) {
            TodayDayPart.Morning -> R.string.text_today_part_morning
            TodayDayPart.Afternoon -> R.string.text_today_part_afternoon
            TodayDayPart.Evening -> R.string.text_today_part_evening
            TodayDayPart.Night -> R.string.text_today_part_night
        },
    )

    Text(
        text = stringResource(
            R.string.text_today_section_day_part,
            when (section.day) {
                today -> stringResource(R.string.option_text_today_day_today)
                else -> section.day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            },
            part,
        ),
        style = TraktTheme.typography.heading6,
        color = TraktTheme.colors.textSecondary,
        modifier = modifier,
    )
}

@Composable
internal fun TodayFeedEntry(
    entry: TodayPersonAction,
    isWatchedToo: Boolean,
    modifier: Modifier = Modifier,
    onMediaClick: (TodayMedia) -> Unit = {},
    onUserClick: (User) -> Unit = {},
) {
    val action = entry.action

    Column(
        verticalArrangement = spacedBy(8.dp),
        modifier = modifier,
    ) {
        PanelMediaCard(
            title = entry.media.title,
            titleOriginal = null,
            subtitle = friendActionLabel(action),
            contentImageUrl = entry.media.images?.getPosterUrl(),
            containerImageUrl = entry.media.images?.getFanartUrl(Images.Size.THUMB),
            more = false,
            watched = isWatchedToo,
            onClick = { onMediaClick(entry.media) },
            onImageClick = { onMediaClick(entry.media) },
            topEndContent = action.milestone?.let { milestone ->
                {
                    TodayMilestoneChip(
                        milestone = milestone,
                        height = UserChipHeight,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            },
            footerContent = {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.weight(1F)) {
                        pastDayLabel(action.activityAt)?.let {
                            Text(
                                text = it,
                                style = TraktTheme.typography.cardSubtitle,
                                color = TraktTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = spacedBy(8.dp),
                        modifier = Modifier.padding(start = 12.dp),
                    ) {
                        action.rating?.let {
                            ActivityItemRating(rating10 = it.toFloat())
                        }
                        AllActivityUserChip(
                            user = action.user,
                            onUserClick = { onUserClick(action.user) },
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        action.comment?.let {
            TodayCommentBubble(comment = it)
        }
    }
}

/** Section headings already place an entry within its day, so only older days are labelled. */
@Composable
private fun pastDayLabel(activityAt: Instant): String? {
    val local = activityAt.toLocal()
    if (local.toLocalDate() == nowLocalDay()) return null
    return local.relativePastDateString()
}

private val PreviewComment = FollowingActivity.Detail.Comment(
    id = 1,
    text = "That finale was something else. Did not see the twist coming at all.",
    gifUrl = null,
    isSpoiler = false,
    isReview = false,
    likeCount = 0,
    replyCount = 0,
)

private val PreviewMovieWatch = TodayPersonAction(
    action = PreviewTodayAction.copy(
        key = "2",
        target = FollowingActivity.Target.MovieTarget(PreviewData.movie1),
        milestone = null,
        watchRating = null,
    ),
    media = TodayMedia.MovieMedia(PreviewData.movie1),
)

private val PreviewShowRating = TodayPersonAction(
    action = PreviewTodayAction.copy(
        key = "3",
        target = FollowingActivity.Target.ShowTarget(PreviewData.show1),
        detail = FollowingActivity.Detail.Rating(rating = 9),
        milestone = null,
        watchRating = null,
    ),
    media = PreviewTodayPersonAction.media,
)

private val PreviewEpisodeComment = TodayPersonAction(
    action = PreviewTodayAction.copy(
        key = "4",
        detail = PreviewComment,
        milestone = null,
        watchRating = null,
    ),
    media = PreviewTodayPersonAction.media,
)

private val PreviewSpoilerReview = TodayPersonAction(
    action = PreviewTodayAction.copy(
        key = "5",
        target = FollowingActivity.Target.MovieTarget(PreviewData.movie1),
        detail = PreviewComment.copy(isSpoiler = true, isReview = true),
        milestone = null,
        watchRating = null,
    ),
    media = TodayMedia.MovieMedia(PreviewData.movie1),
)

@PreviewTraktLightDark
@Composable
private fun SectionHeadingsPreview() {
    val today = LocalDate.now()

    TraktThemePreview {
        Column(verticalArrangement = spacedBy(8.dp)) {
            TodayDayPart.entries.forEach { part ->
                TodayFeedSectionHeading(
                    section = TodayFeedSection(
                        key = part.name,
                        part = part,
                        day = today,
                        entries = persistentListOf(),
                    ),
                    today = today,
                )
            }
            TodayFeedSectionHeading(
                section = TodayFeedSection(
                    key = "yesterday",
                    part = TodayDayPart.Evening,
                    day = today.minusDays(1),
                    entries = persistentListOf(),
                ),
                today = today,
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun WatchMilestoneRatingPreview() {
    TraktThemePreview {
        TodayFeedEntry(
            entry = PreviewTodayPersonAction,
            isWatchedToo = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun MovieWatchPreview() {
    TraktThemePreview {
        TodayFeedEntry(
            entry = PreviewMovieWatch,
            isWatchedToo = false,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun RatingPreview() {
    TraktThemePreview {
        TodayFeedEntry(
            entry = PreviewShowRating,
            isWatchedToo = false,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun CommentPreview() {
    TraktThemePreview {
        TodayFeedEntry(
            entry = PreviewEpisodeComment,
            isWatchedToo = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun SpoilerReviewPreview() {
    TraktThemePreview {
        TodayFeedEntry(
            entry = PreviewSpoilerReview,
            isWatchedToo = false,
        )
    }
}
