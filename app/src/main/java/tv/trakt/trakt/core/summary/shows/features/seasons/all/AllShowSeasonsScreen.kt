package tv.trakt.trakt.core.summary.shows.features.seasons.all

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType.Companion.Confirm
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.comments.features.translation.external.rememberExternalTranslation
import tv.trakt.trakt.core.comments.features.translation.model.CommentTranslationEvent
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole

@Composable
internal fun AllShowSeasonsScreen(
    viewModel: AllShowSeasonsViewModel,
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit,
    onPersonClick: (show: Show, person: Person, role: PersonCreditsRole?) -> Unit,
    onUserClick: (User) -> Unit,
    onListClick: (CustomList) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val openExternalTranslation = rememberExternalTranslation()
    val haptic = LocalHapticFeedback.current
    val snack = LocalSnackbarState.current
    val scope = rememberCoroutineScope()

    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberAllShowSeasonsSheetState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CommentTranslationEvent.OpenExternalTranslation -> {
                    openExternalTranslation(event.text)
                }
            }
        }
    }

    AllShowSeasonsContent(
        state = state,
        modifier = modifier,
        onModeClick = viewModel::setMode,
        onPeopleModeClick = viewModel::setPeopleMode,
        onEpisodeCountReveal = viewModel::logEpisodeCountReveal,
        onCommentsFilterClick = viewModel::setCommentsFilter,
        onCommentsLanguageClick = viewModel::setCommentsLanguage,
        onCommentRepliesClick = {
            viewModel.loadSeasonCommentReplies(it.id)
        },
        onCommentReactionsRequest = {
            viewModel.loadSeasonCommentReactions(it.id)
        },
        onCommentReactionClick = { reaction, comment ->
            viewModel.setSeasonCommentReaction(reaction, comment.id)
        },
        onNewCommentClick = { sheetState.postComment = true },
        onFirstReviewClick = {
            viewModel.logFirstReviewCta()
            sheetState.postComment = true
        },
        onCommentReplyClick = { sheetState.postReply = it to null },
        onCommentReplyUserClick = { comment, user -> sheetState.postReply = comment to user },
        onCommentEditClick = { sheetState.editComment = it },
        onCommentDeleteClick = { sheetState.deleteComment = it },
        onCommentReplyDeleteClick = { sheetState.deleteReply = it },
        onCommentTranslateClick = viewModel::toggleCommentTranslation,
        onCommentRevealSpoiler = viewModel::logSpoilerReveal,
        onCommentUserClick = onUserClick,
        onPersonClick = { person, role -> state.show?.let { onPersonClick(it, person, role) } },
        onSeasonRatingClick = {
            viewModel.addSeasonRating(it)
            haptic.performHapticFeedback(Confirm)
        },
        onSeasonRatingRemoveClick = {
            viewModel.removeSeasonRating()
            haptic.performHapticFeedback(Confirm)
        },
        onEpisodeClick = { viewModel.navigateToEpisode(it.episode) },
        onEpisodeRateClick = { item, rating -> viewModel.setEpisodeRating(item.episode, rating) },
        onSeasonClick = {
            viewModel.loadSeason(it)
            viewModel.loadSeasonPeople(it.season, clear = true)
            viewModel.loadSeasonComments(it.season, clear = true)
        },
        onCheckEpisodeClick = { viewModel.addToWatched(it.episode) },
        onCheckEpisodeLongClick = { sheetState.episodeDate = it },
        onMoreClick = { sheetState.episodeContext = it },
        onSeasonMoreClick = { sheetState.seasonContext = state.items.selectedSeason },
        onBackClick = onNavigateBack,
    )

    AllShowSeasonsSheets(
        state = state,
        sheetState = sheetState,
        viewModel = viewModel,
        onListClick = onListClick,
    )

    LaunchedEffect(state.info) {
        if (state.info == null) return@LaunchedEffect
        scope.launch {
            haptic.performHapticFeedback(Confirm)
            state.info?.get(context)?.let { snack.showSnackbar(it) }
        }
        viewModel.clearInfo()
    }

    LaunchedEffect(state.watchedUntilPrompt) {
        state.watchedUntilPrompt?.let {
            sheetState.confirmWatchedUntil = it
            viewModel.clearWatchedUntilPrompt()
        }
    }

    LaunchedEffect(state.navigateEpisode) {
        state.navigateEpisode?.let {
            onEpisodeClick(it.first, it.second)
            viewModel.clearNavigation()
        }
    }
}
