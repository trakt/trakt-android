package tv.trakt.trakt.core.summary.lore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.core.summary.lore.ui.LoreButton
import tv.trakt.trakt.core.summary.lore.ui.earlierTitlesLabel

@Composable
internal fun MediaLoreView(
    state: MediaLoreState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        ) {
            LoreButton(
                subtitle = state.lore?.let { earlierTitlesLabel(it) },
                onClick = onClick,
            )
        }
    }
}
