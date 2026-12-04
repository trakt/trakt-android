package tv.trakt.trakt.core.summary.recap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.recap.ShowRecapStory
import tv.trakt.trakt.core.summary.lore.ui.LoreMarkdown
import tv.trakt.trakt.core.summary.lore.ui.LoreTimelineItem
import tv.trakt.trakt.core.summary.recap.model.CaughtUp
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private val NodeSize = 28.dp
private val CardPadding = 14.dp
private val ParagraphBreak = Regex("\n{2,}")

@Composable
internal fun RecapStoryTimeline(
    segments: ImmutableList<ShowRecapStory.Segment>,
    seasons: ImmutableList<CaughtUp.Season>,
    nextSeason: Int?,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(segments) {
        mutableStateOf(listOfNotNull(segments.lastOrNull()?.season))
    }

    Column(modifier = modifier) {
        segments.forEachIndexed { index, segment ->
            val open = segment.season in expanded
            var headingHeight by remember { mutableStateOf(NodeSize) }
            val nodeTop = CardPadding + (headingHeight - NodeSize) / 2

            LoreTimelineItem(
                hasNext = nextSeason != null || index < segments.lastIndex,
                nodeWidth = NodeSize,
                lineTop = if (index == 0) nodeTop else 0.dp,
                node = {
                    SeasonNode(
                        number = segment.season,
                        open = open,
                        modifier = Modifier.padding(top = nodeTop),
                    )
                },
            ) {
                StorySeasonCard(
                    segment = segment,
                    season = seasons.firstOrNull { it.number == segment.season },
                    expanded = open,
                    onHeadingHeight = { headingHeight = it },
                    onToggleClick = {
                        expanded = when (segment.season) {
                            in expanded -> expanded - segment.season
                            else -> expanded + segment.season
                        }
                    },
                )
            }
        }

        nextSeason?.let {
            LoreTimelineItem(
                hasNext = false,
                nodeWidth = NodeSize,
                node = { PendingSeasonNode(number = it) },
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NodeSize),
                ) {
                    Text(
                        text = stringResource(R.string.text_recap_story_up_next, it)
                            .replace("·", "•"),
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.paragraphSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonNode(
    number: Int,
    open: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(NodeSize)
            .background(
                color = if (open) TraktTheme.colors.vipAccent else TraktTheme.colors.accent,
                shape = CircleShape,
            ),
    ) {
        Text(
            text = number.toString(),
            color = Color.White,
            style = TraktTheme.typography.meta.copy(fontSize = 12.sp),
        )
    }
}

@Composable
private fun PendingSeasonNode(number: Int) {
    val dashColor = TraktTheme.colors.textSecondary
    val background = TraktTheme.colors.backgroundPrimary

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(NodeSize)
            .background(background, CircleShape)
            .drawBehind {
                val radius = size.minDimension / 2
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                    ),
                )
            },
    ) {
        Text(
            text = number.toString(),
            color = dashColor,
            style = TraktTheme.typography.meta.copy(fontSize = 12.sp),
        )
    }
}

@Composable
private fun StorySeasonCard(
    segment: ShowRecapStory.Segment,
    season: CaughtUp.Season?,
    expanded: Boolean,
    onHeadingHeight: (Dp) -> Unit,
    onToggleClick: () -> Unit,
) {
    val density = LocalDensity.current
    val shape = DefaultCardShape
    val paragraphs = segment.text.trim().split(ParagraphBreak)
    val lead = paragraphs.first()
    val more = paragraphs.drop(1).joinToString("\n\n")
    val textStyle = TraktTheme.typography.paragraphSmaller.copy(
        fontSize = 12.sp,
        lineHeight = 1.4.em,
    )

    Column(
        verticalArrangement = spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, shape = shape)
            .background(TraktTheme.colors.panelCardContainer, shape)
            .onClick(onClick = onToggleClick)
            .padding(CardPadding),
    ) {
        Row(
            horizontalArrangement = spacedBy(8.dp),
            verticalAlignment = CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { onHeadingHeight(with(density) { it.height.toDp() }) },
        ) {
            Column(
                verticalArrangement = spacedBy(1.dp),
                modifier = Modifier.weight(1F),
            ) {
                Text(
                    text = stringResource(R.string.text_season_number, segment.season),
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.cardTitle.copy(fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                season?.let {
                    Text(
                        text = seasonMeta(it),
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.cardSubtitle.copy(fontSize = 11.sp),
                        maxLines = 1,
                    )
                }
            }

            Icon(
                painter = painterResource(R.drawable.ic_chevron_down_small),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(14.dp)
                    .rotate(if (expanded) 180F else 0F),
            )
        }

        LoreMarkdown(
            text = lead,
            color = if (expanded) TraktTheme.colors.textPrimary else TraktTheme.colors.textSecondary,
            style = textStyle,
            maxLines = if (expanded) Int.MAX_VALUE else 2,
        )

        if (expanded && more.isNotBlank()) {
            LoreMarkdown(
                text = more,
                color = TraktTheme.colors.textSecondary,
                style = textStyle,
            )
        }
    }
}

@Composable
private fun seasonMeta(season: CaughtUp.Season): String {
    val episodes = stringResource(R.string.tag_text_number_of_episodes, season.episodes)
    val year = season.year ?: return episodes
    return stringResource(R.string.text_recap_meta_pair, year.toString(), episodes)
        .replace("·", "•")
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        RecapStoryTimeline(
            segments = RecapPreviewData.story.segments,
            seasons = RecapPreviewData.caughtUp.seasons,
            nextSeason = 3,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun FinalePreview() {
    TraktThemePreview {
        RecapStoryTimeline(
            segments = RecapPreviewData.story.segments,
            seasons = RecapPreviewData.caughtUp.seasons,
            nextSeason = null,
            modifier = Modifier.padding(16.dp),
        )
    }
}
