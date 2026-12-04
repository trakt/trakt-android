package tv.trakt.trakt.core.summary.awards.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.awards.AwardCeremonyKey
import tv.trakt.trakt.common.model.awards.AwardEntry
import tv.trakt.trakt.common.model.awards.AwardMedia
import tv.trakt.trakt.core.summary.awards.model.AwardGroup
import tv.trakt.trakt.core.summary.awards.model.AwardTimeline
import tv.trakt.trakt.core.summary.recap.ui.RecapCard
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.theme.TraktTheme

private const val LIST_LIMIT = 3
private const val META_SEPARATOR = " • "
private val DotSize = 8.dp
private val SelectedDotSize = 12.dp
private val TrackHeight = 12.dp
private val DecadeMarkHeight = 8.dp
private val LabelRowHeight = 14.dp
private val MilestoneMaxWidth = 180.dp
private val MinPointSpacing = 12.dp
private val WinLabelMinGap = 40.dp
private val CardBleed = 14.dp

@Composable
internal fun PersonAwardsTimelineView(
    entries: ImmutableList<AwardEntry>,
    topGroup: AwardGroup,
    careerStart: Int?,
    nowYear: Int,
    onMoreClick: () -> Unit,
    onMediaClick: (AwardMedia) -> Unit,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    cardPadding: PaddingValues = PaddingValues(),
) {
    val timeline = remember(entries, careerStart, nowYear) {
        AwardTimeline.from(entries = entries, careerStart = careerStart, nowYear = nowYear)
    }
    val wins = remember(entries) {
        entries.filter { it.won == true }.sortedByDescending { it.year }
    }
    var selectedYear by remember(timeline) { mutableStateOf<Int?>(null) }
    val selected = timeline.years.firstOrNull { it.year == selectedYear }
    val listed = selected?.entries ?: wins.ifEmpty { entries }.take(LIST_LIMIT)

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier,
    ) {
        TraktSectionHeader(
            title = stringResource(R.string.list_title_awards),
            collapsable = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(headerPadding)
                .onClick(onClick = onMoreClick),
        )

        RecapCard(modifier = Modifier.padding(cardPadding)) {
            Column(verticalArrangement = spacedBy(16.dp)) {
                Column(verticalArrangement = spacedBy(2.dp)) {
                    Text(
                        text = awardsHeadline(
                            group = topGroup,
                            highlight = SpanStyle(color = TraktTheme.colors.awardWinner, fontWeight = W600),
                        ),
                        color = TraktTheme.colors.textPrimary,
                        style = TraktTheme.typography.paragraph.copy(fontWeight = W600),
                    )
                    Text(
                        text = stringResource(R.string.text_award_career_since, topGroup.name, timeline.start)
                            .replace("·", "•"),
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.paragraphSmaller
                            .copy(fontSize = 12.sp),
                    )
                }

                TimelineTrack(
                    timeline = timeline,
                    selectedYear = selectedYear,
                    onSelect = { selectedYear = it },
                    onMediaClick = onMediaClick,
                )

                if (timeline.isScrubbable) {
                    Column(verticalArrangement = spacedBy(12.dp)) {
                        listed.forEach { entry ->
                            TimelineEntryRow(entry = entry, onMediaClick = onMediaClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineTrack(
    timeline: AwardTimeline,
    selectedYear: Int?,
    onSelect: (Int?) -> Unit,
    onMediaClick: (AwardMedia) -> Unit,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val wonColor = TraktTheme.colors.awardWinner
    val nomineeColor = TraktTheme.colors.textSecondary
    val axisColor = TraktTheme.colors.chipContainer
    val dimmed = selectedYear != null
    val scrollState = rememberScrollState()
    val minGap = remember(timeline) {
        timeline.years.zipWithNext { a, b -> b.x - a.x }.minOrNull()
    }

    LaunchedEffect(scrollState.maxValue) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val bleed = CardBleed.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = constraints.maxWidth + bleed * 2,
                        maxWidth = constraints.maxWidth + bleed * 2,
                    ),
                )
                layout(constraints.maxWidth, placeable.height) {
                    placeable.placeRelative(-bleed, 0)
                }
            },
    ) {
        val visibleWidth = maxWidth - CardBleed * 2
        val trackWidth = when {
            minGap == null || minGap <= 0F -> visibleWidth
            else -> max(visibleWidth, MinPointSpacing / minGap)
        }

        Box(
            modifier = Modifier
                .horizontalScroll(scrollState, enabled = timeline.isScrubbable)
                .padding(horizontal = CardBleed)
                .width(trackWidth)
                .then(
                    if (timeline.isScrubbable) {
                        Modifier.pointerInput(timeline, rtl) {
                            detectTapGestures { offset ->
                                val ratio = (offset.x / size.width).coerceIn(0F, 1F)
                                val year = timeline.nearestYear(if (rtl) 1F - ratio else ratio)?.year
                                onSelect(if (year == selectedYear) null else year)
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            TimelineTrackContent(
                timeline = timeline,
                trackWidth = trackWidth,
                selectedYear = selectedYear,
                dimmed = dimmed,
                rtl = rtl,
                onMediaClick = onMediaClick,
            )
        }
    }
}

@Composable
private fun TimelineTrackContent(
    timeline: AwardTimeline,
    trackWidth: Dp,
    selectedYear: Int?,
    dimmed: Boolean,
    rtl: Boolean,
    onMediaClick: (AwardMedia) -> Unit,
) {
    val wonColor = TraktTheme.colors.awardWinner
    val nomineeColor = TraktTheme.colors.textSecondary
    val axisColor = TraktTheme.colors.chipContainer
    Column(
        verticalArrangement = spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        timeline.milestones.firstOrNull { !it.isBelow }?.let {
            ClampedAtFraction(x = it.x, height = null) {
                MilestoneLabel(entry = it.entry, onMediaClick = onMediaClick)
            }
        }

        if (timeline.winLabels.isNotEmpty()) {
            val placements = remember(timeline, trackWidth) {
                winLabelRows(timeline.winLabels, trackWidth)
            }
            val rows = if (WinLabelRow.High in placements.values) 2 else 1
            Box(modifier = Modifier.fillMaxWidth()) {
                timeline.winLabels.forEach { label ->
                    val row = placements[label.year] ?: return@forEach
                    ClampedAtFraction(
                        x = label.x,
                        height = LabelRowHeight * rows,
                        topOffset = if (row == WinLabelRow.High) 0.dp else LabelRowHeight * (rows - 1),
                    ) {
                        Text(
                            text = label.year.toString(),
                            color = if (dimmed) wonColor.copy(alpha = 0.4F) else wonColor,
                            style = TraktTheme.typography.meta.copy(fontWeight = W600),
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TrackHeight),
            ) {
                val centerY = size.height / 2
                val toPx = { x: Float -> (if (rtl) 1F - x else x) * size.width }
                drawLine(
                    color = axisColor,
                    start = Offset(0F, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 2.dp.toPx(),
                )
                val markHalf = DecadeMarkHeight.toPx() / 2
                timeline.decadeMarks.forEach { x ->
                    drawLine(
                        color = axisColor,
                        start = Offset(toPx(x), centerY - markHalf),
                        end = Offset(toPx(x), centerY + markHalf),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                timeline.years.firstOrNull { it.year == selectedYear }?.let {
                    drawLine(
                        color = nomineeColor,
                        start = Offset(toPx(it.x), 0F),
                        end = Offset(toPx(it.x), size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                timeline.years.forEach { year ->
                    val isSelected = year.year == selectedYear
                    drawCircle(
                        color = if (year.isWon) wonColor else nomineeColor,
                        radius = (if (isSelected) SelectedDotSize else DotSize).toPx() / 2,
                        center = Offset(toPx(year.x), centerY),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(LabelRowHeight),
        ) {
            timeline.ticks.forEach { tick ->
                ClampedAtFraction(x = tick.x, height = LabelRowHeight) {
                    Text(
                        text = when {
                            tick.isNow -> stringResource(R.string.text_award_timeline_now)
                            else -> tick.year.toString()
                        },
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.meta,
                    )
                }
            }
            timeline.years.firstOrNull { it.year == selectedYear }?.let { year ->
                ClampedAtFraction(x = year.x, height = LabelRowHeight) {
                    Text(
                        text = year.year.toString(),
                        color = if (year.isWon) wonColor else TraktTheme.colors.textPrimary,
                        style = TraktTheme.typography.meta.copy(fontWeight = W600),
                        modifier = Modifier.background(TraktTheme.colors.panelCardContainer),
                    )
                }
            }
        }

        timeline.milestones.firstOrNull { it.isBelow }?.let {
            ClampedAtFraction(x = it.x, height = null) {
                MilestoneLabel(entry = it.entry, onMediaClick = onMediaClick)
            }
        }
    }
}

private enum class WinLabelRow { Low, High }

private fun winLabelRows(
    labels: List<AwardTimeline.WinLabel>,
    trackWidth: Dp,
): Map<Int, WinLabelRow> {
    val lastX = mutableMapOf<WinLabelRow, Float>()
    return labels.mapNotNull { label ->
        val row = listOf(WinLabelRow.Low, WinLabelRow.High).firstOrNull { row ->
            lastX[row]?.let { trackWidth * (label.x - it) >= WinLabelMinGap } ?: true
        }
        row?.let {
            lastX[it] = label.x
            label.year to it
        }
    }.toMap()
}

@Composable
private fun ClampedAtFraction(
    x: Float,
    height: Dp?,
    topOffset: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (height != null) Modifier.height(height) else Modifier),
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val layoutHeight = height?.roundToPx() ?: placeable.height
        layout(constraints.maxWidth, layoutHeight) {
            val left = (x * constraints.maxWidth - placeable.width / 2F)
                .toInt()
                .coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
            placeable.placeRelative(left, topOffset.roundToPx())
        }
    }
}

@Composable
private fun MilestoneLabel(
    entry: AwardEntry,
    onMediaClick: (AwardMedia) -> Unit,
) {
    Column(
        verticalArrangement = spacedBy(2.dp),
        modifier = Modifier.widthIn(max = MilestoneMaxWidth),
    ) {
        if (entry.won == true) {
            AwardTag(won = true)
        }
        Text(
            text = entry.category,
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOfNotNull(entry.media?.title, entry.year.toString()).joinToString(META_SEPARATOR),
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.paragraphSmaller,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.onClick(enabled = entry.media != null) {
                entry.media?.let(onMediaClick)
            },
        )
    }
}

@Composable
private fun TimelineEntryRow(
    entry: AwardEntry,
    onMediaClick: (AwardMedia) -> Unit,
) {
    Row(
        horizontalArrangement = spacedBy(8.dp),
        verticalAlignment = CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .onClick(enabled = entry.media != null) {
                entry.media?.let(onMediaClick)
            },
    ) {
        AwardTag(won = entry.won)
        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.weight(1F),
        ) {
            Text(
                text = entry.category,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmaller.copy(
                    fontWeight = W500,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(entry.media?.title, entry.year.toString()).joinToString(META_SEPARATOR),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller.copy(
                    fontSize = 12.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun previewEntry(
    category: String,
    title: String,
    year: Int,
    won: Boolean?,
) = AwardEntry(
    ceremonySlug = AwardCeremonyKey.Oscars.slug,
    ceremonyName = "Academy Awards",
    ceremony = AwardCeremonyKey.Oscars,
    edition = null,
    category = category,
    year = year,
    won = won,
    personSlug = null,
    personName = null,
    personImageUrl = null,
    media = AwardMedia(
        type = MediaType.Movie,
        id = TraktId(1),
        slug = SlugId(title.lowercase()),
        title = title,
    ),
)

private val PreviewEntries = listOf(
    previewEntry("Best Actress", "The Iron Lady", 2012, won = true),
    previewEntry("Best Actress", "Doubt", 2009, won = false),
    previewEntry("Best Supporting Actress", "Into the Woods", 2015, won = false),
    previewEntry("Best Actress", "Sophie's Choice", 1983, won = true),
    previewEntry("Best Supporting Actress", "Kramer vs. Kramer", 1980, won = true),
    previewEntry("Best Actress", "The Post", 2018, won = false),
).toImmutableList()

private val PreviewMilestones = PreviewEntries.take(2).toImmutableList()

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Column(
            verticalArrangement = spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(16.dp),
        ) {
            PersonAwardsTimelineView(
                entries = PreviewEntries,
                topGroup = AwardGroup.fromEntries(PreviewEntries).first(),
                careerStart = 1977,
                nowYear = 2026,
                onMoreClick = {},
                onMediaClick = {},
            )
            PersonAwardsTimelineView(
                entries = PreviewMilestones,
                topGroup = AwardGroup.fromEntries(PreviewMilestones).first(),
                careerStart = 1977,
                nowYear = 2026,
                onMoreClick = {},
                onMediaClick = {},
            )
        }
    }
}
