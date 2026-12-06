package tv.trakt.trakt.core.settings.features.genres

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.ui.components.TraktBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GenresSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean,
    title: String,
    subtitle: String,
    current: ImmutableList<MediaGenre>,
    onApply: (List<MediaGenre>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetScope = rememberCoroutineScope()

    if (active) {
        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            GenresView(
                title = title,
                subtitle = subtitle,
                current = current,
                onApply = { genres ->
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onApply(genres)
                                onDismiss()
                            }
                        }
                },
            )
        }
    }
}
