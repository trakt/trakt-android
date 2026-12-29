@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.comments.ui.richtext

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.core.comments.model.CommentMention
import tv.trakt.trakt.ui.components.LocalSheetDismiss
import tv.trakt.trakt.ui.components.TraktBottomSheet

@Composable
internal fun MentionPickerSheet(
    visible: Boolean,
    mentions: ImmutableList<CommentMention>,
    onPick: (CommentMention) -> Unit,
    onDismiss: () -> Unit,
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
) {
    if (visible) {
        TraktBottomSheet(
            sheetState = state,
            contentWindowInsets = { WindowInsets() },
            onDismiss = onDismiss,
        ) {
            val dismiss = LocalSheetDismiss.current

            MentionPickerView(
                mentions = mentions,
                onPick = { mention -> dismiss { onPick(mention) } },
                modifier = Modifier
                    .fillMaxHeight(0.66F)
                    .padding(top = 8.dp),
            )
        }
    }
}
