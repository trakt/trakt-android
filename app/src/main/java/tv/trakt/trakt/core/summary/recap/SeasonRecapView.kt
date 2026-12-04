package tv.trakt.trakt.core.summary.recap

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.core.summary.lore.ui.LoreButton
import tv.trakt.trakt.core.summary.recap.ui.recapScopeLabel
import tv.trakt.trakt.resources.R

@Composable
internal fun SeasonRecapView(
    state: SeasonRecapState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        modifier = modifier,
    ) {
        val caughtUp = state.caughtUp
        if (caughtUp != null) {
            Box(
                contentAlignment = Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 17.dp),
            ) {
                LoreButton(
                    title = stringResource(R.string.button_text_catch_up),
                    subtitle = recapScopeLabel(caughtUp),
                    icon = R.drawable.ic_replay,
                    onClick = onClick,
                )
            }
        }
    }
}
