package tv.trakt.trakt.core.summary.lore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.summary.lore.ui.LorePill
import tv.trakt.trakt.core.summary.lore.ui.LoreSheet
import tv.trakt.trakt.core.summary.lore.ui.earlierTitlesLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MediaLoreView(
    viewModel: MediaLoreViewModel,
    mediaTitle: String,
    onVipClick: (VipUpsellSource) -> Unit,
    onPersonClick: (SlugId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheetVisible by rememberSaveable { mutableStateOf(false) }

    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            LorePill(
                label = state.lore?.let { earlierTitlesLabel(it) },
                onClick = {
                    viewModel.onOpen()
                    sheetVisible = true
                },
            )
        }
    }

    LoreSheet(
        state = state,
        mediaTitle = mediaTitle,
        visible = sheetVisible && state.lore != null,
        onTabClick = viewModel::selectTab,
        onRevealClick = viewModel::onReveal,
        onVipClick = { onVipClick(state.upsellSource) },
        onVipSeen = viewModel::onUpsellSeen,
        onPersonClick = onPersonClick,
        onDismiss = { sheetVisible = false },
    )
}
