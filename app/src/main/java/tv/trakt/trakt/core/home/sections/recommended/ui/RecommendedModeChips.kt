package tv.trakt.trakt.core.home.sections.recommended.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.components.chips.FilterChipGroup
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun RecommendedModeChips(
    selectedMode: RecommendedMode,
    headerPadding: PaddingValues,
    modifier: Modifier = Modifier,
    chipHeight: Dp = 28.dp,
    onModeClick: (RecommendedMode) -> Unit = {},
) {
    FilterChipGroup(
        modifier = modifier,
        paddingHorizontal = headerPadding,
        paddingVertical = PaddingValues(bottom = 3.dp),
    ) {
        for (mode in RecommendedMode.entries) {
            FilterChip(
                selected = selectedMode == mode,
                text = stringResource(mode.displayRes),
                height = chipHeight,
                leadingContent = {
                    Icon(
                        painter = painterResource(mode.iconRes),
                        contentDescription = null,
                        tint = TraktTheme.colors.textPrimaryOnAccent,
                        modifier = Modifier
                            .size(FilterChipDefaults.IconSize)
                            .graphicsLayer {
                                translationX = (-1).dp.toPx()
                            },
                    )
                },
                onClick = { onModeClick(mode) },
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        RecommendedModeChips(
            selectedMode = RecommendedMode.ComingSoon,
            headerPadding = PaddingValues(16.dp),
        )
    }
}
