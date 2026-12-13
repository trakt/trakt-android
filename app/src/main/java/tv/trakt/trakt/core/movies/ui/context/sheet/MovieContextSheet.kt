@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.movies.ui.context.sheet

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
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.lists.features.manage.ManageListsSheet
import tv.trakt.trakt.core.mixtape.navigation.LocalStartMixtape
import tv.trakt.trakt.core.movies.ui.context.MovieContextView
import tv.trakt.trakt.core.offline.toActionErrorMessage
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration
import tv.trakt.trakt.ui.snackbar.showWatchlistAdded
import kotlin.random.Random.Default.nextInt

@Composable
internal fun MovieContextSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    movie: Movie?,
    shareSource: String,
    showWatched: Boolean = true,
    showRecommended: Boolean = false,
    onHideRecommendation: (Movie) -> Unit = {},
    onWhyThis: () -> Unit = {},
    onWatchedChange: () -> Unit = {},
    onListClick: (CustomList) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetScope = rememberCoroutineScope()
    val viewModelKey = remember(movie) { nextInt().toString() }
    var listsTarget by remember { mutableStateOf<ManageListsTarget?>(null) }

    if (movie != null) {
        val localSnack = LocalSnackbarState.current
        val startMixtape = LocalStartMixtape.current
        val localRes = LocalResources.current

        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            MovieContextView(
                movie = movie,
                shareTarget = movie.toShareTarget(shareSource),
                showWatched = showWatched,
                showRecommended = showRecommended,
                viewModel = koinViewModel(
                    key = viewModelKey,
                    parameters = { parametersOf(movie) },
                ),
                onAddWatched = {
                    onWatchedChange()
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
                        localSnack.showWatchlistAdded(
                            resources = localRes,
                            movie = movie,
                            onChangeList = { listsTarget = ManageListsTarget.MovieTarget(movie) },
                        )
                    }
                },
                onRemoveWatched = {
                    onWatchedChange()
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
                            onHideRecommendation(movie)
                            onDismiss()
                        },
                        message = null,
                    )
                },
                onWhyThis = { onWhyThis() },
                onListsClick = {
                    listsTarget = ManageListsTarget.MovieTarget(movie)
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
                                    start(MediaType.Movie, movie.ids.trakt)
                                }
                            }
                    }
                },
                onCheckIn = {
                    sheetScope.launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onDismiss()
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
