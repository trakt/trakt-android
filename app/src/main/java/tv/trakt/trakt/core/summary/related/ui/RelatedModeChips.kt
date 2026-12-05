package tv.trakt.trakt.core.summary.related.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.core.summary.related.model.RelatedMode
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.components.chips.FilterChipGroup
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun RelatedModeChips(
    selectedMode: RelatedMode,
    headerPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onModeClick: (RelatedMode) -> Unit = {},
) {
    FilterChipGroup(
        modifier = modifier,
        paddingHorizontal = headerPadding,
        paddingVertical = PaddingValues(bottom = 3.dp),
    ) {
        for (mode in RelatedMode.entries) {
            FilterChip(
                selected = selectedMode == mode,
                text = stringResource(mode.displayRes),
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

@Preview
@Composable
private fun Preview() {
    TraktTheme {
        RelatedModeChips(
            selectedMode = RelatedMode.Personal,
            headerPadding = PaddingValues(16.dp),
        )
    }
}
