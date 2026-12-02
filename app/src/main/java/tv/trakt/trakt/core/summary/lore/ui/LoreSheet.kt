package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.core.applinks.rememberAppLinkUriHandler
import tv.trakt.trakt.core.summary.lore.MediaLoreState
import tv.trakt.trakt.core.summary.lore.model.LoreTab
import tv.trakt.trakt.ui.components.TraktBottomSheet

private const val SHEET_HEIGHT_FRACTION = 0.9F

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoreSheet(
    state: MediaLoreState,
    mediaTitle: String,
    visible: Boolean,
    onTabClick: (LoreTab) -> Unit,
    onRevealClick: () -> Unit,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
    onPersonClick: (SlugId) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
) {
    if (!visible) return

    val sheetScope = rememberCoroutineScope()
    val sheetHeight = LocalWindowInfo.current.containerDpSize.height * SHEET_HEIGHT_FRACTION

    fun hideThen(action: () -> Unit) {
        sheetScope
            .launch { sheetState.hide() }
            .invokeOnCompletion {
                if (!sheetState.isVisible) {
                    onDismiss()
                    action()
                }
            }
    }

    val linkHandler = rememberAppLinkUriHandler(
        onPersonClick = { slug -> hideThen { onPersonClick(slug) } },
    )

    TraktBottomSheet(
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets() },
        onDismiss = onDismiss,
    ) {
        CompositionLocalProvider(LocalUriHandler provides linkHandler) {
            LoreView(
                state = state,
                mediaTitle = mediaTitle,
                onTabClick = onTabClick,
                onRevealClick = onRevealClick,
                onVipClick = { hideThen(onVipClick) },
                onVipSeen = onVipSeen,
                modifier = Modifier
                    .height(sheetHeight)
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp),
            )
        }
    }
}
