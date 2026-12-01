package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val HeadingMinHeight = 40.dp
private val CountMinWidth = 20.dp
private val PillShape = RoundedCornerShape(50)

@Composable
internal fun TodayOverviewHeading(
    text: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    end: @Composable (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HeadingMinHeight),
    ) {
        Text(
            text = text,
            style = TraktTheme.typography.heading5,
            color = TraktTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1F, fill = false),
        )

        val hasCount = count != null && count > 0
        if (end != null || hasCount) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(8.dp),
                modifier = Modifier.padding(start = 12.dp),
            ) {
                end?.invoke()
                if (hasCount) {
                    Text(
                        text = count.toString(),
                        style = TraktTheme.typography.meta,
                        color = TraktTheme.colors.textPrimaryOnAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .background(
                                when (TraktTheme.colors.isLight) {
                                    true -> TraktTheme.colors.accent
                                    false -> TraktTheme.colors.accentPalette.shade400
                                },
                                PillShape,
                            )
                            .defaultMinSize(minWidth = CountMinWidth)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TodayPlayButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val color = when (TraktTheme.colors.isLight) {
        true -> TraktTheme.colors.accent
        false -> TraktTheme.colors.accentPalette.shade400
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(4.dp),
        modifier = modifier.onClick(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_play),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = TraktTheme.typography.buttonTertiary,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
internal fun TodayWatchedTooTag(
    modifier: Modifier = Modifier,
    full: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(4.dp),
        modifier = modifier
            .background(TraktTheme.colors.tagChipContainer, PillShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check_double),
            contentDescription = null,
            tint = TraktTheme.colors.tagChipContent,
            modifier = Modifier.size(12.dp),
        )
        if (full) {
            Text(
                text = stringResource(R.string.tag_text_today_watched_too),
                style = TraktTheme.typography.meta,
                color = TraktTheme.colors.tagChipContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 1.dp),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Column(verticalArrangement = spacedBy(12.dp)) {
            TodayOverviewHeading(
                text = stringResource(R.string.text_today_from_friends),
                count = 8,
                end = {
                    TodayPlayButton(
                        text = stringResource(R.string.button_text_play_all_stories),
                        onClick = {},
                    )
                },
            )
            TodayWatchedTooTag(full = true)
            TodayWatchedTooTag()
        }
    }
}
