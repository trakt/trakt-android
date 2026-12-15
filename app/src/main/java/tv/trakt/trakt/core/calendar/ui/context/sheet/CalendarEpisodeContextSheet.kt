@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.calendar.ui.context.sheet

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.LocalWatchlistPromptState
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget
import tv.trakt.trakt.common.model.calendar.CalendarItem
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.calendar.ui.context.CalendarEpisodeContextView
import tv.trakt.trakt.core.lists.features.manage.ManageListsSheet
import tv.trakt.trakt.core.offline.toActionErrorMessage
import tv.trakt.trakt.core.share.panel.episodeShareTarget
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration
import kotlin.random.Random.Default.nextInt

@Composable
internal fun CalendarEpisodeContextSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    item: CalendarItem.EpisodeItem?,
    shareSource: String,
    showWatchlist: Boolean = true,
    showDrop: Boolean = false,
    onDataChange: () -> Unit = {},
    onListClick: (CustomList) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetScope = rememberCoroutineScope()
    val viewModelKey = remember(item) { nextInt().toString() }
    var listsTarget by remember { mutableStateOf<ManageListsTarget?>(null) }

    if (item != null) {
        val localSnack = LocalSnackbarState.current
        val watchlistPrompt = LocalWatchlistPromptState.current
        val localRes = LocalResources.current

        fun dismissWithMessage(message: String?) {
            sheetScope.dismissWithMessage(
                state = state,
                snackHost = localSnack,
                onDismiss = onDismiss,
                message = message,
            )
        }

        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            CalendarEpisodeContextView(
                item = item,
                shareTarget = item.show.episodeShareTarget(item.episode, shareSource),
                showWatchlist = showWatchlist,
                showDrop = showDrop,
                viewModel = koinViewModel(
                    key = viewModelKey,
                    parameters = { parametersOf(item) },
                ),
                onAddWatched = {
                    dismissWithMessage(localRes.getString(R.string.text_info_history_added))
                },
                onRemoveWatched = {
                    dismissWithMessage(localRes.getString(R.string.text_info_history_removed))
                },
                onAddWatchlist = {
                    dismissWithMessage(null)
                    sheetScope.launch {
                        watchlistPrompt.show(
                            show = item.show,
                            onChangeList = { listsTarget = ManageListsTarget.ShowTarget(item.show) },
                        )
                    }
                },
                onRemoveWatchlist = {
                    dismissWithMessage(localRes.getString(R.string.text_info_watchlist_removed))
                },
                onListsClick = {
                    listsTarget = ManageListsTarget.ShowTarget(item.show)
                    sheetScope.launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onDismiss()
                            }
                        }
                },
                onDropped = {
                    onDataChange()
                    dismissWithMessage(localRes.getString(R.string.text_info_show_dropped))
                },
                onError = { error ->
                    dismissWithMessage(error.toActionErrorMessage(localRes))
                },
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .padding(horizontal = 24.dp),
            )
        }
    }

    ManageListsSheet(
        target = listsTarget,
        onListClick = onListClick,
        onDismiss = { listsTarget = null },
    )
}

private fun CoroutineScope.dismissWithMessage(
    state: SheetState,
    onDismiss: () -> Unit,
    snackHost: SnackbarHostState,
    message: String?,
) {
    launch { state.hide() }
        .invokeOnCompletion {
            if (!state.isVisible) {
                onDismiss()
            }
        }

    if (message == null) return

    launch {
        val job = this@dismissWithMessage.launch {
            snackHost.showSnackbar(message)
        }
        delay(ShortSnackDuration)
        job.cancel()
    }
}
