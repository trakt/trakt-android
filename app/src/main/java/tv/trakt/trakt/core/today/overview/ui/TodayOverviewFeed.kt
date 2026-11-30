package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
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
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.rememberAppLocale
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.home.sections.activity.features.all.views.AllActivityUserChip
import tv.trakt.trakt.core.today.overview.model.TodayDayPart
import tv.trakt.trakt.core.today.overview.model.TodayFeedSection
import tv.trakt.trakt.core.today.overview.model.TodayPersonAction
import tv.trakt.trakt.core.today.stories.ui.TodayCommentBubble
import tv.trakt.trakt.core.today.stories.ui.TodayMilestoneChip
import tv.trakt.trakt.core.today.stories.ui.TodayRatingTag
import tv.trakt.trakt.core.today.stories.ui.friendActionLabel
import tv.trakt.trakt.core.today.stories.ui.friendActionTime
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.PanelMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme
import java.time.LocalDate
import java.time.format.TextStyle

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
        text = when (section.day) {
            today -> part
            else -> stringResource(
                R.string.text_today_section_day_part,
                section.day.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                part,
            )
        },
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
            footerContent = {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = spacedBy(6.dp),
                        modifier = Modifier.weight(1F),
                    ) {
                        action.milestone?.let {
                            TodayMilestoneChip(milestone = it)
                        }
                        Text(
                            text = friendActionTime(action.activityAt),
                            style = TraktTheme.typography.cardSubtitle,
                            color = TraktTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = spacedBy(8.dp),
                        modifier = Modifier.padding(start = 12.dp),
                    ) {
                        action.rating?.let {
                            TodayRatingTag(rating10 = it.toFloat())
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

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        TodayFeedEntry(
            entry = PreviewTodayPersonAction,
            isWatchedToo = true,
        )
    }
}
