@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.lists.sections.personal.features.context.movie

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
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.movies.ui.MovieMetaFooter
import tv.trakt.trakt.core.movies.ui.context.MovieContextState
import tv.trakt.trakt.core.movies.ui.context.MovieContextViewModel
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.core.share.panel.ShareMenuButton
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.GhostButton
import tv.trakt.trakt.ui.components.confirmation.RemoveConfirmationSheet
import tv.trakt.trakt.ui.components.dateselection.DateSelectionSheet
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun ListMovieContextView(
    movie: Movie,
    shareTarget: ShareTarget,
    list: CustomList,
    viewModel: MovieContextViewModel,
    modifier: Modifier = Modifier,
    onAddWatched: (Movie) -> Unit,
    onAddWatchlist: (Movie) -> Unit,
    onRemoveWatched: (Movie) -> Unit,
    onRemoveWatchlist: (Movie) -> Unit,
    onRemoveList: (Movie) -> Unit,
    onCheckIn: () -> Unit,
    onError: (Exception) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var confirmRemoveListSheet by remember { mutableStateOf(false) }
    var confirmRemoveWatchlistSheet by remember { mutableStateOf(false) }
    var confirmRemoveWatchedSheet by remember { mutableStateOf(false) }
    var dateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(
        state.loadingWatched,
        state.loadingWatchlist,
        state.loadingCheckIn,
        state.loadingList,
    ) {
        when {
            state.loadingWatched == LoadingState.Done -> {
                when {
                    !state.isWatched || state.isWatchlist -> onAddWatched(movie)
                    else -> onRemoveWatched(movie)
                }
            }
            state.loadingWatchlist == LoadingState.Done -> {
                when {
                    !state.isWatchlist -> onAddWatchlist(movie)
                    else -> onRemoveWatchlist(movie)
                }
            }
            state.loadingCheckIn == LoadingState.Done -> {
                onCheckIn()
            }
            state.loadingList == LoadingState.Done -> {
                onRemoveList(movie)
            }
        }
    }

    LaunchedEffect(state.error) {
        state.error?.let { onError(it) }
    }

    ListMovieContextViewContent(
        movie = movie,
        shareTarget = shareTarget,
        state = state,
        modifier = modifier,
        onWatchedClick = {
            when {
                state.isWatched && !state.isWatchlist -> {
                    confirmRemoveWatchedSheet = true
                }

                else -> {
                    dateSheet = true
                }
            }
        },
        onWatchlistClick = {
            when {
                state.isWatchlist -> confirmRemoveWatchlistSheet = true
                else -> viewModel.addToWatchlist()
            }
        },
        onRemoveListClick = {
            confirmRemoveListSheet = true
        },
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
            movie.title,
        ),
    )

    RemoveConfirmationSheet(
        active = confirmRemoveWatchedSheet,
        onYes = {
            confirmRemoveWatchedSheet = false
            viewModel.removeFromWatched()
        },
        onNo = { confirmRemoveWatchedSheet = false },
        title = stringResource(R.string.button_text_remove_from_history),
        message = stringResource(
            R.string.warning_prompt_remove_from_watched,
            movie.title,
        ),
    )

    RemoveConfirmationSheet(
        active = confirmRemoveListSheet,
        onYes = {
            confirmRemoveListSheet = false
            viewModel.removeFromList()
        },
        onNo = { confirmRemoveListSheet = false },
        title = stringResource(R.string.button_text_remove_from_list),
        message = stringResource(
            R.string.warning_prompt_remove_from_personal_list,
            movie.title,
            list.name,
        ),
    )

    DateSelectionSheet(
        active = dateSheet,
        title = movie.title,
        nowWatchingVisible = true,
        onResult = viewModel::addToWatched,
        onCheckIn = viewModel::addToCheckIn,
        onDismiss = {
            dateSheet = false
        },
    )
}

@Composable
private fun ListMovieContextViewContent(
    movie: Movie,
    shareTarget: ShareTarget,
    state: MovieContextState,
    modifier: Modifier = Modifier,
    onWatchedClick: () -> Unit = {},
    onWatchlistClick: () -> Unit = {},
    onRemoveListClick: () -> Unit = {},
) {
    Column(
        verticalArrangement = spacedBy(0.dp),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = spacedBy(2.dp),
        ) {
            Text(
                text = movie.title,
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

            MovieMetaFooter(
                movie = movie,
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

        ActionButtons(
            movie = movie,
            state = state,
            onWatchedClick = onWatchedClick,
            onWatchlistClick = onWatchlistClick,
            onRemoveListClick = onRemoveListClick,
        )

        ShareMenuButton(
            target = shareTarget,
            enabled = !state.isLoadingOrDone,
            modifier = Modifier.padding(
                top = TraktTheme.spacing.contextItemsSpace,
            ),
        )
    }
}

@Composable
private fun ActionButtons(
    movie: Movie,
    state: MovieContextState,
    onWatchedClick: () -> Unit,
    onWatchlistClick: () -> Unit,
    onRemoveListClick: () -> Unit,
) {
    val isReleased = remember { movie.isReleased }
    val isLoadingOrDone = state.isLoadingOrDone

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.contextItemsSpace),
        modifier = Modifier.padding(top = 14.dp),
    ) {
        if (isReleased) {
            if (state.isWatched && !state.isWatchlist) {
                GhostButton(
                    enabled = !isLoadingOrDone,
                    loading = state.loadingWatched.isLoading ||
                        state.loadingWatched.isDone ||
                        state.loadingCheckIn.isLoading,
                    text = stringResource(R.string.button_text_remove_from_history),
                    onClick = onWatchedClick,
                    icon = painterResource(R.drawable.ic_trash),
                    iconSize = 22.dp,
                    iconSpace = 16.dp,
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = -6.dp.toPx()
                        },
                )
            } else {
                GhostButton(
                    enabled = !isLoadingOrDone,
                    loading = state.loadingWatched.isLoading ||
                        state.loadingWatched.isDone ||
                        state.loadingCheckIn.isLoading,
                    text = stringResource(R.string.button_text_track),
                    iconSize = 22.dp,
                    iconSpace = 16.dp,
                    onClick = onWatchedClick,
                    icon = painterResource(R.drawable.ic_check_2),
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = -6.dp.toPx()
                        },
                )
            }
        }

        GhostButton(
            enabled = !isLoadingOrDone,
            loading = state.loadingList.isLoading,
            text = stringResource(R.string.button_text_remove_from_list),
            onClick = onRemoveListClick,
            iconSize = 22.dp,
            iconSpace = 16.dp,
            icon = painterResource(R.drawable.ic_minus),
            modifier = Modifier
                .graphicsLayer {
                    translationX = -6.dp.toPx()
                },
        )

        GhostButton(
            enabled = !isLoadingOrDone,
            loading = state.loadingWatchlist.isLoading || state.loadingWatchlist.isDone,
            text = when {
                state.isWatchlist -> stringResource(R.string.button_text_remove_from_watchlist)
                else -> stringResource(R.string.button_text_watchlist)
            },
            onClick = onWatchlistClick,
            iconSize = 22.dp,
            iconSpace = 16.dp,
            icon = when {
                state.isWatchlist -> painterResource(R.drawable.ic_bookmark_on)
                else -> painterResource(R.drawable.ic_bookmark_off)
            },
            modifier = Modifier
                .graphicsLayer {
                    translationX = -6.dp.toPx()
                },
        )
    }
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
            ListMovieContextViewContent(
                state = MovieContextState(),
                movie = PreviewData.movie1,
                shareTarget = PreviewData.movie1.toShareTarget(source = "preview"),
            )
        }
    }
}
