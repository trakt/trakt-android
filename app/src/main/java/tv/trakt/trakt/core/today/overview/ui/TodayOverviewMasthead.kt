package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W400
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.dayMonthFormat
import tv.trakt.trakt.common.helpers.extensions.fullDayFormat
import tv.trakt.trakt.common.helpers.extensions.nowLocal
import tv.trakt.trakt.common.helpers.extensions.rememberAppLocale
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import tv.trakt.trakt.core.today.overview.model.TodayRange
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.theme.TraktTheme
import java.text.NumberFormat

private val SkeletonShape = RoundedCornerShape(100)
private val SummarySkeletonWidth = 140.dp
private val SummarySkeletonHeight = 14.dp
private val CountSkeletonWidth = 16.dp
private val CountSkeletonHeight = 12.dp

@Composable
internal fun TodayOverviewTitleBar(
    day: TodayDayKind,
    range: TodayRange,
    summary: String?,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(TraktTheme.size.titleBarHeight),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back_arrow),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
        )
        TraktHeader(
            title = when (day) {
                TodayDayKind.Week -> stringResource(R.string.text_today_headline_week)
                else -> dayName(day)
            },
            subtitle = dateLine(day = day, range = range),
            modifier = Modifier.weight(1F),
        )
        when {
            summary != null -> {
                Text(
                    text = summary,
                    style = TraktTheme.typography.meta.copy(
                        fontWeight = W400,
                        lineHeight = 1.2.em,
                    ),
                    color = TraktTheme.colors.textSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            }
            isLoading -> {
                Box(
                    modifier = Modifier
                        .size(SummarySkeletonWidth, SummarySkeletonHeight)
                        .background(rememberShimmerColor(), SkeletonShape),
                )
            }
        }
    }
}

@Composable
internal fun TodayOverviewMasthead(
    day: TodayDayKind,
    dayCounts: ImmutableMap<TodayDayKind, Int>?,
    modifier: Modifier = Modifier,
    onDayClick: (TodayDayKind) -> Unit = {},
) {
    TodayDayLinks(
        selected = day,
        counts = dayCounts,
        onClick = onDayClick,
        modifier = modifier,
    )
}

@Composable
private fun TodayDayLinks(
    selected: TodayDayKind,
    counts: ImmutableMap<TodayDayKind, Int>?,
    onClick: (TodayDayKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = rememberAppLocale()
    val numberFormat = remember(locale) { NumberFormat.getInstance(locale) }

    Row(
        horizontalArrangement = spacedBy(TraktTheme.spacing.chipsSpace),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        TodayDayKind.entries.forEach { day ->
            val chipContentColor = when (day) {
                selected -> TraktTheme.colors.textPrimaryOnAccent
                else -> TraktTheme.colors.textPrimary
            }

            FilterChip(
                selected = day == selected,
                text = dayName(day),
                height = 32.dp,
                endAlwaysVisible = true,
                endContent = {
                    when (val count = counts?.get(day)) {
                        null -> {
                            if (counts == null) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(CountSkeletonWidth, CountSkeletonHeight)
                                        .background(
                                            color = rememberShimmerColor(
                                                initial = chipContentColor.copy(alpha = 0.33F),
                                                target = chipContentColor.copy(alpha = 0.12F),
                                            ),
                                            shape = SkeletonShape,
                                        ),
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = " • ${numberFormat.format(count)}",
                                style = TraktTheme.typography.buttonTertiary,
                                color = when (day) {
                                    selected -> TraktTheme.colors.textPrimaryOnAccent
                                    else -> TraktTheme.colors.textPrimary
                                },
                            )
                        }
                    }
                },
                onClick = { onClick(day) },
            )
        }
    }
}

@Composable
private fun rememberShimmerColor(
    initial: Color = TraktTheme.colors.skeletonContainer,
    target: Color = TraktTheme.colors.skeletonShimmer,
): Color {
    val color by rememberInfiniteTransition(label = "todayMastheadShimmer")
        .animateColor(
            initialValue = initial,
            targetValue = target,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "todayMastheadShimmerColor",
        )
    return color
}

@Composable
internal fun dayName(day: TodayDayKind): String {
    return stringResource(
        when (day) {
            TodayDayKind.Today -> R.string.option_text_today_day_today
            TodayDayKind.Yesterday -> R.string.option_text_today_day_yesterday
            TodayDayKind.Week -> R.string.option_text_today_day_week
        },
    )
}

@Composable
private fun dateLine(
    day: TodayDayKind,
    range: TodayRange,
): String {
    if (day == TodayDayKind.Yesterday) {
        return range.start.toLocal().format(fullDayFormat())
    }

    val format = dayMonthFormat()
    return stringResource(
        R.string.text_today_date_range,
        range.start.toLocal().format(format),
        range.end.toLocal().format(format),
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Column {
            TodayOverviewTitleBar(
                day = TodayDayKind.Yesterday,
                range = TodayRange.forDay(TodayDayKind.Yesterday, nowLocal()),
                summary = "7 activities from 4 people",
                isLoading = false,
            )
            TodayOverviewMasthead(
                day = TodayDayKind.Yesterday,
                dayCounts = persistentMapOf(
                    TodayDayKind.Today to 12,
                    TodayDayKind.Yesterday to 30,
                    TodayDayKind.Week to 154,
                ),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun LoadingPreview() {
    TraktThemePreview {
        Column {
            TodayOverviewTitleBar(
                day = TodayDayKind.Week,
                range = TodayRange.forDay(TodayDayKind.Week, nowLocal()),
                summary = null,
                isLoading = true,
            )
            TodayOverviewMasthead(
                day = TodayDayKind.Week,
                dayCounts = null,
            )
        }
    }
}
