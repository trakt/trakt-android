package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.dayMonthFormat
import tv.trakt.trakt.common.helpers.extensions.fullDayFormat
import tv.trakt.trakt.common.helpers.extensions.nowLocal
import tv.trakt.trakt.common.helpers.extensions.rememberAppLocale
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import tv.trakt.trakt.core.today.overview.model.TodayRange
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.theme.TraktTheme
import java.text.NumberFormat
import java.time.ZoneId

private val SkeletonShape = RoundedCornerShape(4.dp)
private val SummarySkeletonWidth = 200.dp
private val SummarySkeletonHeight = 14.dp
private val CountSkeletonWidth = 16.dp
private val CountSkeletonHeight = 10.dp

@Composable
internal fun TodayOverviewMasthead(
    day: TodayDayKind,
    range: TodayRange,
    summary: String?,
    isLoading: Boolean,
    dayCounts: ImmutableMap<TodayDayKind, Int>?,
    modifier: Modifier = Modifier,
    onDayClick: (TodayDayKind) -> Unit = {},
) {
    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        Column(verticalArrangement = spacedBy(2.dp)) {
            Text(
                text = dateLine(day = day, range = range).uppercase(),
                style = TraktTheme.typography.meta,
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
            )
            Text(
                text = when (day) {
                    TodayDayKind.Week -> stringResource(R.string.text_today_headline_week)
                    else -> dayName(day)
                },
                style = TraktTheme.typography.heading3,
                color = TraktTheme.colors.textPrimary,
                maxLines = 1,
            )
            when {
                summary != null -> Text(
                    text = summary,
                    style = TraktTheme.typography.paragraphSmall,
                    color = TraktTheme.colors.textSecondary,
                    maxLines = 2,
                )
                isLoading -> Box(
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .size(SummarySkeletonWidth, SummarySkeletonHeight)
                        .background(TraktTheme.colors.skeletonContainer, SkeletonShape),
                )
            }
        }

        TodayDayLinks(
            selected = day,
            counts = dayCounts,
            onClick = onDayClick,
        )
    }
}

@Composable
private fun TodayDayLinks(
    selected: TodayDayKind,
    counts: ImmutableMap<TodayDayKind, Int>?,
    onClick: (TodayDayKind) -> Unit,
) {
    val locale = rememberAppLocale()
    val numberFormat = remember(locale) { NumberFormat.getInstance(locale) }

    Row(
        horizontalArrangement = spacedBy(TraktTheme.spacing.chipsSpace),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        TodayDayKind.entries.forEach { day ->
            FilterChip(
                selected = day == selected,
                text = dayName(day),
                height = 32.dp,
                endAlwaysVisible = true,
                endContent = {
                    when (val count = counts?.get(day)) {
                        null -> if (counts == null) {
                            Box(
                                modifier = Modifier
                                    .size(CountSkeletonWidth, CountSkeletonHeight)
                                    .background(TraktTheme.colors.skeletonContainer, SkeletonShape),
                            )
                        }
                        else -> Text(
                            text = numberFormat.format(count),
                            style = TraktTheme.typography.meta,
                            color = TraktTheme.colors.textSecondary,
                        )
                    }
                },
                onClick = { onClick(day) },
            )
        }
    }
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
    val zone = ZoneId.systemDefault()
    if (day != TodayDayKind.Week) {
        val date = when (day) {
            TodayDayKind.Yesterday -> range.start
            else -> range.end
        }
        return date.atZone(zone).format(fullDayFormat())
    }

    val format = dayMonthFormat()
    return stringResource(
        R.string.text_today_date_range,
        range.start.atZone(zone).format(format),
        range.end.atZone(zone).format(format),
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        TodayOverviewMasthead(
            day = TodayDayKind.Today,
            range = TodayRange.forDay(TodayDayKind.Today, nowLocal()),
            summary = "12 activities from 4 people",
            isLoading = false,
            dayCounts = persistentMapOf(
                TodayDayKind.Today to 12,
                TodayDayKind.Yesterday to 30,
                TodayDayKind.Week to 154,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun LoadingPreview() {
    TraktThemePreview {
        TodayOverviewMasthead(
            day = TodayDayKind.Week,
            range = TodayRange.forDay(TodayDayKind.Week, nowLocal()),
            summary = null,
            isLoading = true,
            dayCounts = null,
        )
    }
}
