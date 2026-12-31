@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.summary.episodes.features.comments

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.toGifQuery
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.comments.features.deletecomment.DeleteCommentSheet
import tv.trakt.trakt.core.comments.features.editcomment.EditCommentSheet
import tv.trakt.trakt.core.comments.features.media.MediaCommentsState
import tv.trakt.trakt.core.comments.features.media.MediaCommentsViewModel
import tv.trakt.trakt.core.comments.features.postcomment.PostCommentSheet
import tv.trakt.trakt.core.comments.features.postreply.PostReplySheet
import tv.trakt.trakt.core.comments.features.translation.external.rememberExternalTranslation
import tv.trakt.trakt.core.comments.features.translation.model.CommentTranslationEvent
import tv.trakt.trakt.core.comments.model.CommentsMedia
import tv.trakt.trakt.core.comments.model.MentionSource
import tv.trakt.trakt.core.summary.ui.reviews.ReviewsState

@Stable
internal class EpisodeReviewsSheetState {
    var postComment by mutableStateOf(false)
    var postReply by mutableStateOf<Pair<Comment, User?>?>(null)
    var editComment by mutableStateOf<Comment?>(null)
    var deleteComment by mutableStateOf<Comment?>(null)
    var deleteReply by mutableStateOf<Comment?>(null)
}

@Composable
internal fun rememberEpisodeReviewsSheetState(): EpisodeReviewsSheetState {
    return remember { EpisodeReviewsSheetState() }
}

internal fun MediaCommentsState.toReviewsState(mediaWatched: Boolean): ReviewsState {
    return ReviewsState(
        user = user,
        comments = items ?: EmptyImmutableList,
        replies = replies,
        repliesLoading = repliesLoading,
        loading = loading != Done,
        filter = filter,
        language = language,
        reactions = reactions ?: ReviewsState().reactions,
        userReactions = userReactions ?: ReviewsState().userReactions,
        translations = translations,
        mediaWatched = mediaWatched,
        coverUrl = show?.images?.getFanartUrl(),
    )
}

@Composable
internal fun EpisodeReviewsSheets(
    viewModel: MediaCommentsViewModel,
    state: MediaCommentsState,
    sheetState: EpisodeReviewsSheetState,
) {
    val openExternalTranslation = rememberExternalTranslation()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CommentTranslationEvent.OpenExternalTranslation -> {
                    openExternalTranslation(event.text)
                }
            }
        }
    }

    val media = state.media as? CommentsMedia.ForEpisode
    val mentionSource = media?.let {
        MentionSource.Episode(
            showId = it.show.ids.trakt,
            season = it.episode.season,
            episode = it.episode.number,
        )
    }
    val gifQuery = MediaType.Episode.toGifQuery(media?.show?.title)

    PostCommentSheet(
        active = sheetState.postComment,
        mediaId = media?.episode?.ids?.trakt,
        mediaType = MediaType.Episode,
        mediaTitle = media?.show?.title,
        mentionSource = mentionSource,
        onCommentPost = viewModel::addComment,
        onDismiss = { sheetState.postComment = false },
    )

    PostReplySheet(
        active = sheetState.postReply != null,
        comment = sheetState.postReply?.first,
        user = sheetState.postReply?.second,
        mentionSource = mentionSource,
        gifQuery = gifQuery,
        onReplyPost = viewModel::addReply,
        onDismiss = { sheetState.postReply = null },
    )

    EditCommentSheet(
        comment = sheetState.editComment,
        gifQuery = gifQuery,
        mentionSource = mentionSource,
        onCommentEdit = viewModel::updateComment,
        onDismiss = { sheetState.editComment = null },
    )

    DeleteCommentSheet(
        active = sheetState.deleteComment != null,
        commentId = sheetState.deleteComment?.id?.toTraktId(),
        onDeleted = viewModel::deleteComment,
        onDismiss = { sheetState.deleteComment = null },
    )

    DeleteCommentSheet(
        isReply = true,
        active = sheetState.deleteReply != null,
        commentId = sheetState.deleteReply?.id?.toTraktId(),
        onDeleted = {
            sheetState.deleteReply?.let {
                viewModel.deleteReply(
                    parentId = it.parentId.toTraktId(),
                    replyId = it.id.toTraktId(),
                )
            }
        },
        onDismiss = { sheetState.deleteReply = null },
    )
}
