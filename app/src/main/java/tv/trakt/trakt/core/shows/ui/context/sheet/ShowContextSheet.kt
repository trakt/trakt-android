@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.shows.ui.context.sheet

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
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.lists.features.manage.ManageListsSheet
import tv.trakt.trakt.core.mixtape.navigation.LocalStartMixtape
import tv.trakt.trakt.core.offline.toActionErrorMessage
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.core.shows.ui.context.ShowContextView
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration
import kotlin.random.Random.Default.nextInt

@Composable
internal fun ShowContextSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    show: Show?,
    shareSource: String,
    showWatched: Boolean = true,
    showRecommended: Boolean = false,
    onHideRecommendation: (Show) -> Unit = {},
    onWhyThis: () -> Unit = {},
    onListEpisodesClick: ((Show) -> Unit)? = null,
    onListClick: (CustomList) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetScope = rememberCoroutineScope()
    val viewModelKey = remember(show) { nextInt().toString() }
    var listsTarget by remember { mutableStateOf<ManageListsTarget?>(null) }

    if (show != null) {
        val localSnack = LocalSnackbarState.current
        val watchlistPrompt = LocalWatchlistPromptState.current
        val startMixtape = LocalStartMixtape.current
        val localRes = LocalResources.current

        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            ShowContextView(
                show = show,
                shareTarget = show.toShareTarget(shareSource),
                showWatched = showWatched,
                showRecommended = showRecommended,
                viewModel = koinViewModel(
                    key = viewModelKey,
                    parameters = { parametersOf(show) },
                ),
                onAddWatched = {
                    sheetScope.dismissWithMessage(
                        state = state,
                        snackHost = localSnack,
                        onDismiss = onDismiss,
                        message = localRes.getString(R.string.text_info_history_added),
                    )
                },
                onAddWatchlist = {
                    sheetScope.dismissWithMessage(
                        state = state,
                        snackHost = localSnack,
                        onDismiss = onDismiss,
                        message = null,
                    )
                    sheetScope.launch {
                        watchlistPrompt.show(
                            show = show,
                            onChangeList = { listsTarget = ManageListsTarget.ShowTarget(show) },
                        )
                    }
                },
                onRemoveWatched = {
                    sheetScope.dismissWithMessage(
                        state = state,
                        snackHost = localSnack,
                        onDismiss = onDismiss,
                        message = localRes.getString(R.string.text_info_history_removed),
                    )
                },
                onRemoveWatchlist = {
                    sheetScope.dismissWithMessage(
                        state = state,
                        snackHost = localSnack,
                        onDismiss = onDismiss,
                        message = localRes.getString(R.string.text_info_watchlist_removed),
                    )
                },
                onHideRecommendation = {
                    sheetScope.dismissWithMessage(
                        state = state,
                        snackHost = localSnack,
                        onDismiss = {
                            onHideRecommendation(show)
                            onDismiss()
                        },
                        message = null,
                    )
                },
                onWhyThis = { onWhyThis() },
                onListEpisodesClick = onListEpisodesClick?.let { listEpisodes ->
                    {
                        sheetScope.launch { state.hide() }
                            .invokeOnCompletion {
                                if (!state.isVisible) {
                                    onDismiss()
                                    listEpisodes(show)
                                }
                            }
                    }
                },
                onListsClick = {
                    listsTarget = ManageListsTarget.ShowTarget(show)
                    sheetScope.dismissWithMessage(
                        state = state,
                        snackHost = localSnack,
                        onDismiss = onDismiss,
                        message = null,
                    )
                },
                onMixtapeClick = startMixtape?.let { start ->
                    {
                        sheetScope.launch { state.hide() }
                            .invokeOnCompletion {
                                if (!state.isVisible) {
                                    onDismiss()
                                    start(MediaType.Show, show.ids.trakt)
                                }
                            }
                    }
                },
                onError = { error ->
                    sheetScope.dismissWithMessage(
                        state = state,
                        snackHost = localSnack,
                        onDismiss = onDismiss,
                        message = error.toActionErrorMessage(localRes),
                    )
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

    message?.let {
        launch {
            val job = this@dismissWithMessage.launch {
                snackHost.showSnackbar(message)
            }
            delay(ShortSnackDuration)
            job.cancel()
        }
    }
}
