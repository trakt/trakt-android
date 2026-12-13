@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.lists.sections.watchlist.features.context.shows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.customAnnotatedString
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.core.share.panel.ShareMenuButton
import tv.trakt.trakt.core.shows.ui.ShowMetaFooter
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.GhostButton
import tv.trakt.trakt.ui.components.confirmation.ConfirmationSheet
import tv.trakt.trakt.ui.components.confirmation.RemoveConfirmationSheet
import tv.trakt.trakt.ui.components.dateselection.DateSelectionSheet
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun WatchlistShowContextView(
    show: Show,
    shareTarget: ShareTarget,
    watched: Boolean,
    viewModel: WatchlistShowContextViewModel,
    modifier: Modifier = Modifier,
    addLocally: Boolean,
    onAddWatched: (Show) -> Unit,
    onRemoveWatchlist: (Show) -> Unit,
    onListsClick: () -> Unit,
    onError: (Exception) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var confirmRemoveWatchlistSheet by remember { mutableStateOf(false) }
    var confirmAddWatchedSheet by remember { mutableStateOf(false) }
    var dateSheet by remember { mutableStateOf<Show?>(null) }

    LaunchedEffect(state.loadingWatched, state.loadingWatchlist) {
        when {
            state.loadingWatched == Done -> onAddWatched(show)
            state.loadingWatchlist == Done -> onRemoveWatchlist(show)
        }
    }

    LaunchedEffect(state.error) {
        state.error?.let { onError(it) }
    }

    WatchlistShowContextViewContent(
        show = show,
        shareTarget = shareTarget,
        watched = watched,
        state = state,
        modifier = modifier,
        onWatchedClick = {
            if (addLocally) {
                confirmAddWatchedSheet = true
            } else {
                onAddWatched(show)
            }
        },
        onWatchlistClick = {
            confirmRemoveWatchlistSheet = true
        },
        onListsClick = onListsClick,
    )

    RemoveConfirmationSheet(
        active = confirmRemoveWatchlistSheet,
        onYes = {
            confirmRemoveWatchlistSheet = false
            viewModel.removeFromWatchlist()
        },
        onNo = { confirmRemoveWatchlistSheet = false },
        title = stringResource(R.string.button_text_watchlist),
        message = stringResource(
            R.string.warning_prompt_remove_from_watchlist,
            show.title,
        ),
    )

    ConfirmationSheet(
        active = confirmAddWatchedSheet,
        onYes = {
            confirmAddWatchedSheet = false
            dateSheet = show
        },
        onNo = { confirmAddWatchedSheet = false },
        title = stringResource(R.string.button_text_mark_as_watched),
        annotatedMessage = customAnnotatedString(
            stringResource(
                R.string.warning_prompt_mark_as_watched_show_android,
                show.airedEpisodes,
                show.title,
            ),
            style = TraktTheme.typography.paragraph.toSpanStyle()
                .copy(
                    fontWeight = FontWeight.W600,
                    textDecoration = TextDecoration.Underline,
                ),
        ),
        holdToYes = true,
        yesText = stringResource(R.string.button_text_hold_to_confirm),
    )

    DateSelectionSheet(
        show = dateSheet,
        onDateSelected = viewModel::addToWatched,
        onDismiss = {
            dateSheet = null
        },
    )
}

@Composable
private fun WatchlistShowContextViewContent(
    show: Show,
    shareTarget: ShareTarget,
    watched: Boolean,
    state: WatchlistShowContextState,
    modifier: Modifier = Modifier,
    onWatchedClick: () -> Unit = {},
    onWatchlistClick: () -> Unit = {},
    onListsClick: () -> Unit = {},
) {
    Column(
        verticalArrangement = spacedBy(0.dp),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = spacedBy(2.dp),
        ) {
            Text(
                text = show.title,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.heading3,
                maxLines = 1,
                overflow = Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = TraktTheme.typography.heading3.fontSize,
                    minFontSize = 20.sp,
                    stepSize = 2.sp,
                ),
            )

            ShowMetaFooter(
                show = show,
                secondary = true,
                textStyle = TraktTheme.typography.paragraphSmaller,
            )
        }

        Spacer(
            modifier = Modifier
                .padding(top = 22.dp)
                .background(TraktTheme.colors.separator)
                .fillMaxWidth()
                .height(1.dp),
        )

        if (state.user != null) {
            ShowActionButtons(
                show = show,
                watched = watched,
                watchOnlyOnce = state.user.settings?.watchOnlyOnce,
                state = state,
                onWatchedClick = onWatchedClick,
                onWatchlistClick = onWatchlistClick,
                onListsClick = onListsClick,
            )
        }

        ShareMenuButton(
            target = shareTarget,
            modifier = Modifier.padding(
                top = when {
                    state.user != null -> TraktTheme.spacing.contextItemsSpace
                    else -> 14.dp
                },
            ),
        )
    }
}

@Composable
private fun ShowActionButtons(
    show: Show,
    watched: Boolean,
    watchOnlyOnce: Boolean?,
    state: WatchlistShowContextState,
    onWatchedClick: () -> Unit,
    onWatchlistClick: () -> Unit,
    onListsClick: () -> Unit,
) {
    val isReleased = show.rememberReleased()

    val isLoadingOrDone =
        state.loadingWatched.isLoading ||
            state.loadingWatchlist.isLoading ||
            state.loadingWatchlist.isDone ||
            state.loadingWatched.isDone

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.contextItemsSpace),
        modifier = Modifier.padding(top = 14.dp),
    ) {
        if (isReleased) {
            if (!watched || watchOnlyOnce != true) {
                GhostButton(
                    text = when {
                        !watched -> stringResource(R.string.button_text_track)
                        else -> stringResource(R.string.button_text_watch_again)
                    },
                    icon = when {
                        !watched -> painterResource(R.drawable.ic_check_2)
                        else -> painterResource(R.drawable.ic_check_double)
                    },
                    enabled = !isLoadingOrDone,
                    loading = state.loadingWatched.isLoading || state.loadingWatched.isDone,
                    iconSize = 20.dp,
                    iconSpace = 16.dp,
                    onClick = onWatchedClick,
                    modifier = Modifier.graphicsLayer {
                        translationX = -6.dp.toPx()
                    },
                )
            }
        }

        GhostButton(
            enabled = !isLoadingOrDone,
            loading = state.loadingWatchlist.isLoading || state.loadingWatchlist.isDone,
            text = stringResource(R.string.button_text_remove_from_watchlist),
            onClick = onWatchlistClick,
            iconSize = 24.dp,
            iconSpace = 16.dp,
            icon = painterResource(R.drawable.ic_bookmark_on),
            modifier = Modifier
                .graphicsLayer {
                    translationX = -8.5.dp.toPx()
                },
        )

        GhostButton(
            enabled = !isLoadingOrDone,
            text = stringResource(R.string.button_text_manage_lists),
            onClick = onListsClick,
            iconSize = 22.dp,
            iconSpace = 16.dp,
            icon = painterResource(R.drawable.ic_lists_off),
            modifier = Modifier
                .graphicsLayer {
                    translationX = -6.dp.toPx()
                },
        )
    }
}

@Composable
private fun DateSelectionSheet(
    show: Show?,
    onDateSelected: (DateSelectionResult?) -> Unit,
    onDismiss: () -> Unit,
) {
    DateSelectionSheet(
        active = show != null,
        title = show?.title.orEmpty(),
        subtitle = null,
        onResult = {
            if (show == null) return@DateSelectionSheet
            onDateSelected(it)
        },
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalCoilApi::class)
@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF212427,
)
@Composable
private fun Preview() {
    TraktTheme {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.Blue.toArgb())
        }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            WatchlistShowContextViewContent(
                state = WatchlistShowContextState(
                    user = PreviewData.user1,
                ),
                show = PreviewData.show1,
                shareTarget = PreviewData.show1.toShareTarget(source = "preview"),
                watched = false,
            )
        }
    }
}
