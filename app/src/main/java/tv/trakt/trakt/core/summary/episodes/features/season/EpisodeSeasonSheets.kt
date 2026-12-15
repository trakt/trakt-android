@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.summary.episodes.features.season

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType.Companion.Confirm
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.lists.features.manage.ManageListsSheet
import tv.trakt.trakt.core.summary.shows.features.context.episodes.EpisodeContextSheet
import tv.trakt.trakt.core.summary.shows.features.seasons.model.EpisodeItem
import tv.trakt.trakt.core.summary.shows.features.seasons.watcheduntil.WatchedUntilSheet
import tv.trakt.trakt.helpers.extensions.spoilerFreeTitle
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.confirmation.ConfirmationSheet
import tv.trakt.trakt.ui.components.confirmation.RemoveConfirmationSheet
import tv.trakt.trakt.ui.components.dateselection.DateSelectionSheet
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration

@Stable
internal class EpisodeSeasonSheetState {
    var date by mutableStateOf<EpisodeItem?>(null)
    var context by mutableStateOf<EpisodeItem?>(null)
}

@Composable
internal fun rememberEpisodeSeasonSheetState(): EpisodeSeasonSheetState {
    return remember { EpisodeSeasonSheetState() }
}

@Composable
internal fun EpisodeSeasonSheets(
    viewModel: EpisodeSeasonViewModel,
    state: EpisodeSeasonState,
    sheetState: EpisodeSeasonSheetState,
    user: User?,
    onListClick: (CustomList) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snack = LocalSnackbarState.current

    val scope = rememberCoroutineScope()
    var confirmRemoveSheet by remember { mutableStateOf<EpisodeItem?>(null) }
    var listsSheet by remember { mutableStateOf<ManageListsTarget?>(null) }
    var watchedUntilSheet by remember { mutableStateOf<Episode?>(null) }
    var confirmWatchedUntilSheet by remember { mutableStateOf<Episode?>(null) }

    EpisodeContextSheet(
        show = state.show,
        episodeItem = sheetState.context,
        onTrackClick = {
            sheetState.date = it
        },
        onWatchedUntilClick = {
            watchedUntilSheet = it.episode
        },
        onRemoveClick = {
            confirmRemoveSheet = it
        },
        onListsClick = when {
            user == null -> {
                null
            }
            else -> {
                { item ->
                    state.show?.let { show ->
                        listsSheet = ManageListsTarget.EpisodeTarget(show, item.episode)
                    }
                }
            }
        },
        onDismiss = {
            sheetState.context = null
        },
    )

    ManageListsSheet(
        target = listsSheet,
        onListClick = onListClick,
        onDismiss = {
            listsSheet = null
        },
    )

    WatchedUntilSheet(
        show = state.show,
        episode = watchedUntilSheet,
        onDismiss = {
            watchedUntilSheet = null
        },
    )

    ConfirmationSheet(
        active = confirmWatchedUntilSheet != null,
        title = stringResource(R.string.button_text_watched_until_here),
        message = stringResource(
            R.string.button_label_watched_until_here,
            confirmWatchedUntilSheet?.title.orEmpty(),
        ),
        yesText = stringResource(R.string.button_text_watched_until_here),
        onYes = {
            watchedUntilSheet = confirmWatchedUntilSheet
            confirmWatchedUntilSheet = null
        },
        onNo = { confirmWatchedUntilSheet = null },
    )

    RemoveConfirmationSheet(
        active = confirmRemoveSheet != null,
        onYes = {
            confirmRemoveSheet?.let {
                viewModel.removeFromWatched(it.episode)
                confirmRemoveSheet = null
            }
        },
        onNo = { confirmRemoveSheet = null },
        title = stringResource(R.string.button_text_remove_from_history),
        message = stringResource(
            R.string.warning_prompt_remove_from_watched,
            "${confirmRemoveSheet?.episode?.title}",
        ),
    )

    DateSelectionSheet(
        active = sheetState.date != null,
        title = state.show?.title ?: "",
        subtitle = sheetState.date?.episode?.spoilerFreeTitle() ?: "",
        onResult = { result ->
            sheetState.date?.let {
                viewModel.addToWatched(
                    episodeToAdd = it.episode,
                    customDate = result,
                )
            }
        },
        onDismiss = {
            sheetState.date = null
        },
    )

    LaunchedEffect(state.watchedUntilPrompt) {
        state.watchedUntilPrompt?.let {
            confirmWatchedUntilSheet = it
            viewModel.clearWatchedUntilPrompt()
        }
    }

    LaunchedEffect(state.info) {
        if (state.info == null) {
            return@LaunchedEffect
        }

        haptic.performHapticFeedback(Confirm)
        with(scope) {
            val job = launch {
                state.info?.get(context)?.let {
                    snack.showSnackbar(it)
                }
            }
            delay(ShortSnackDuration)
            job.cancel()
        }

        viewModel.clearInfo()
    }
}
