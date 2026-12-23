package tv.trakt.trakt.core.summary.people.episodes

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.ui.components.TraktBottomSheet
import kotlin.random.Random.Default.nextInt

private const val SHEET_HEIGHT_FRACTION = 0.85F

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonEpisodesSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    target: PersonEpisodesTarget?,
    onDismiss: () -> Unit,
) {
    val viewModelKey = remember(target) { nextInt().toString() }
    val sheetHeight = LocalWindowInfo.current.containerDpSize.height * SHEET_HEIGHT_FRACTION

    if (target != null) {
        TraktBottomSheet(
            sheetState = state,
            contentWindowInsets = { WindowInsets() },
            onDismiss = onDismiss,
        ) {
            PersonEpisodesView(
                show = target.show,
                viewModel = koinViewModel(
                    key = viewModelKey,
                    parameters = { parametersOf(target) },
                ),
                modifier = Modifier
                    .height(sheetHeight)
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp),
            )
        }
    }
}
