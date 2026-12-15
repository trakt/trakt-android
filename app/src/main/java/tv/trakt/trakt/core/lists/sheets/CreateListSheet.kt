package tv.trakt.trakt.core.lists.sheets

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.lists.sheets.create.CreateListView
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateListSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean,
    onListCreated: () -> Unit,
    onAddCollaboratorsClick: (CustomList) -> Unit,
    onDismiss: () -> Unit,
) {
    val localSnack = LocalSnackbarState.current
    val localRes = LocalResources.current

    val sheetScope = rememberCoroutineScope()
    val viewModelKey = remember(active) { Random.nextInt().toString() }

    if (active) {
        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            CreateListView(
                viewModel = koinViewModel(
                    key = viewModelKey,
                ),
                onListCreated = { offerCollaborators ->
                    if (offerCollaborators) {
                        onListCreated()
                        return@CreateListView
                    }

                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onListCreated()
                                onDismiss()
                            }
                        }

                    sheetScope.launch {
                        val job = sheetScope.launch {
                            localSnack.showSnackbar(localRes.getString(R.string.text_info_list_created))
                        }
                        delay(ShortSnackDuration)
                        job.cancel()
                    }
                },
                onAddCollaboratorsClick = { list ->
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onDismiss()
                                onAddCollaboratorsClick(list)
                            }
                        }
                },
                onNotNowClick = {
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onDismiss()
                            }
                        }
                },
                onError = {
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onDismiss()
                            }
                        }

                    sheetScope.launch {
                        val job = sheetScope.launch {
                            localSnack.showSnackbar(localRes.getString(R.string.error_text_unexpected_error_short))
                        }
                        delay(ShortSnackDuration)
                        job.cancel()
                    }
                },
                onListLimitError = {
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onDismiss()
                            }
                        }

                    sheetScope.launch {
                        val job = sheetScope.launch {
                            localSnack.showSnackbar(localRes.getString(R.string.error_text_lists_limit))
                        }
                        delay(ShortSnackDuration)
                        job.cancel()
                    }
                },
            )
        }
    }
}
