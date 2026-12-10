package tv.trakt.trakt.ui.components.seasonal

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.model.SeasonalTheme
import tv.trakt.trakt.ui.theme.model.upcomingYear

@Composable
internal fun SeasonalThemeIcon(
    modifier: Modifier = Modifier,
    season: SeasonalTheme,
    enabled: Boolean,
    size: Dp = 26.dp,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = when {
            enabled -> TraktTheme.colors.accentPalette.shade400
            else -> TraktTheme.colors.textPrimary
        },
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TraktTheme.spacing.chipsSpace),
        modifier = modifier.onClick(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(season.icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size),
        )

        if (season == SeasonalTheme.NewYear) {
            val upcomingYear = remember { season.upcomingYear(nowLocalDay()) }
            Text(
                text = (if (enabled) upcomingYear else upcomingYear - 1).toString(),
                color = tint,
                style = TraktTheme.typography.buttonTertiary,
            )
        }
    }
}

@Preview
@Composable
private fun SeasonalThemeIconPreview() {
    TraktTheme {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            SeasonalTheme.entries.forEach { season ->
                SeasonalThemeIcon(
                    season = season,
                    enabled = true,
                    onClick = {},
                )
                SeasonalThemeIcon(
                    season = season,
                    enabled = false,
                    onClick = {},
                )
            }
        }
    }
}
