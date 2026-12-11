package tv.trakt.trakt.core.filters.views

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktRangeSlider
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.theme.TraktTheme

private const val RATING_MIN = 0
private const val RATING_MAX = 100

@Composable
internal fun RatingFilters(
    rangeOf: (RatingSource) -> Pair<Int, Int>?,
    onRangeChange: (RatingSource, Pair<Int, Int>?) -> Unit,
    onLinkedRangeChange: (Pair<Int, Int>?) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val isLinked = RatingSource.entries.map(rangeOf).distinct().size == 1

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180F else 0F,
        label = "chevronRotation",
    )

    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .onClick { onExpandedChange(!expanded) },
        ) {
            Text(
                text = stringResource(R.string.header_ratings),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.buttonTertiary,
            )

            Icon(
                painter = painterResource(R.drawable.ic_arrow_dropdown),
                contentDescription = null,
                tint = TraktTheme.colors.textSecondary,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        rotationZ = chevronRotation
                    },
            )
        }

        when {
            expanded -> {
                RatingSource.entries.forEach { source ->
                    RatingSourceFilter(
                        source = source,
                        range = rangeOf(source),
                        enabled = enabled,
                        onRangeChange = { onRangeChange(source, it) },
                    )
                }
            }

            isLinked -> {
                LinkedRatingFilter(
                    range = rangeOf(RatingSource.Trakt),
                    enabled = enabled,
                    onRangeChange = onLinkedRangeChange,
                )
            }

            else -> {
                RatingSourceChips(
                    rangeOf = rangeOf,
                    onClick = { onExpandedChange(true) },
                )
            }
        }
    }
}

@Composable
private fun LinkedRatingFilter(
    range: Pair<Int, Int>?,
    enabled: Boolean,
    onRangeChange: (Pair<Int, Int>?) -> Unit,
) {
    val rangeValue = remember(range) {
        mutableStateOf(range.toSliderRange())
    }

    Column(
        verticalArrangement = spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(
                R.string.advanced_filter_label_ratings,
                rangeValue.value.start.toInt(),
                rangeValue.value.endInclusive.toInt(),
            ),
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.buttonTertiary,
            maxLines = 1,
            overflow = Ellipsis,
        )

        RatingSlider(
            value = rangeValue.value,
            enabled = enabled,
            onValueChange = { rangeValue.value = it },
            onValueChangeFinished = { onRangeChange(rangeValue.value.toRange()) },
        )

        RatingTicks(source = RatingSource.Trakt)
    }
}

@Composable
private fun RatingSourceFilter(
    source: RatingSource,
    range: Pair<Int, Int>?,
    enabled: Boolean,
    onRangeChange: (Pair<Int, Int>?) -> Unit,
) {
    val rangeValue = remember(range) {
        mutableStateOf(range.toSliderRange())
    }

    Column(
        verticalArrangement = spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Image(
                    painter = painterResource(source.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(
                        when {
                            source == RatingSource.Imdb -> 20.dp
                            else -> 14.dp
                        },
                    ),
                )

                Text(
                    text = stringResource(source.labelRes),
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.buttonTertiary,
                    maxLines = 1,
                    overflow = Ellipsis,
                )
            }

            Text(
                text = rangeText(source, rangeValue.value.toRange()),
                color = when {
                    rangeValue.value.toRange() == RATING_MIN to RATING_MAX -> TraktTheme.colors.textSecondary
                    else -> TraktTheme.colors.textPrimary
                },
                style = TraktTheme.typography.buttonTertiary,
                maxLines = 1,
            )
        }

        RatingSlider(
            value = rangeValue.value,
            enabled = enabled,
            onValueChange = { rangeValue.value = it },
            onValueChangeFinished = { onRangeChange(rangeValue.value.toRange()) },
        )

        RatingTicks(source = source)
    }
}

@Composable
private fun RatingSourceChips(
    rangeOf: (RatingSource) -> Pair<Int, Int>?,
    onClick: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = spacedBy(8.dp),
        verticalArrangement = spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        RatingSource.entries.forEach { source ->
            val range = rangeOf(source)
            if (range != null) {
                FilterChip(
                    selected = true,
                    text = rangeText(source, range),
                    height = 32.dp,
                    leadingAlwaysVisible = true,
                    leadingContent = {
                        Image(
                            painter = painterResource(source.iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    onClick = onClick,
                )
            }
        }
    }
}

@Composable
private fun RatingSlider(
    value: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    TraktRangeSlider(
        value = value,
        enabled = enabled,
        valueRange = RATING_MIN.toFloat()..RATING_MAX.toFloat(),
        steps = RATING_MAX - RATING_MIN - 1,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(
            activeTrackColor = TraktTheme.colors.accent,
            inactiveTrackColor = Color.White,
            thumbColor = TraktTheme.colors.accent,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
            disabledActiveTrackColor = TraktTheme.colors.dialogOnContainer,
            disabledActiveTickColor = TraktTheme.colors.dialogOnContainer,
            disabledThumbColor = TraktTheme.colors.dialogOnContainer,
            disabledInactiveTrackColor = TraktTheme.colors.dialogOnContainer,
            disabledInactiveTickColor = TraktTheme.colors.dialogOnContainer,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(25.dp),
    )
}

@Composable
private fun RatingTicks(source: RatingSource) {
    Box(
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            listOf(RATING_MIN, RATING_MAX).forEach { value ->
                RatingTick(text = source.formatValue(value))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 46.dp),
        ) {
            for (value in 20..80 step 20) {
                RatingTick(
                    text = source.formatValue(value),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RatingTick(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = TraktTheme.colors.textSecondary,
        style = TraktTheme.typography.meta,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun rangeText(
    source: RatingSource,
    range: Pair<Int, Int>?,
): String {
    return when {
        range == null || range == RATING_MIN to RATING_MAX -> {
            stringResource(R.string.option_text_all)
        }
        else -> {
            stringResource(
                R.string.list_summary_range_between,
                source.formatValue(range.first),
                source.formatValue(range.second),
            )
        }
    }
}

private fun RatingSource.formatValue(value: Int): String {
    return when (this) {
        RatingSource.Imdb -> if (value % 10 == 0) "${value / 10}" else "${value / 10f}"
        RatingSource.Trakt,
        RatingSource.RottenTomatoes,
        RatingSource.RottenTomatoesAudience,
        -> "$value%"
    }
}

private fun Pair<Int, Int>?.toSliderRange(): ClosedFloatingPointRange<Float> {
    return (this?.first ?: RATING_MIN).toFloat()..(this?.second ?: RATING_MAX).toFloat()
}

private fun ClosedFloatingPointRange<Float>.toRange(): Pair<Int, Int> {
    return start.toInt() to endInclusive.toInt()
}

@get:DrawableRes
private val RatingSource.iconRes: Int
    get() = when (this) {
        RatingSource.Trakt -> R.drawable.ic_trakt_icon
        RatingSource.Imdb -> R.drawable.ic_imdb_color
        RatingSource.RottenTomatoes -> R.drawable.ic_rotten_tomato
        RatingSource.RottenTomatoesAudience -> R.drawable.ic_rotten_audience_upright
    }

@get:StringRes
private val RatingSource.labelRes: Int
    get() = when (this) {
        RatingSource.Trakt -> R.string.label_rating_source_trakt
        RatingSource.Imdb -> R.string.label_rating_source_imdb
        RatingSource.RottenTomatoes -> R.string.label_rating_source_rotten_tomatoes
        RatingSource.RottenTomatoesAudience -> R.string.header_ratings_rotten_tomatoes_audience
    }

@Preview(
    showBackground = true,
    backgroundColor = 0xFF212427,
)
@Composable
private fun LinkedPreview() {
    TraktTheme {
        RatingFilters(
            rangeOf = { 60 to 100 },
            onRangeChange = { _, _ -> },
            onLinkedRangeChange = {},
            expanded = false,
            onExpandedChange = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF212427,
)
@Composable
private fun SplitPreview() {
    TraktTheme {
        RatingFilters(
            rangeOf = GlobalFilter.Default
                .withRatingRange(RatingSource.Imdb, 70 to 100)
                .withRatingRange(RatingSource.RottenTomatoes, 80 to 100)::ratingRange,
            onRangeChange = { _, _ -> },
            onLinkedRangeChange = {},
            expanded = true,
            onExpandedChange = {},
        )
    }
}
