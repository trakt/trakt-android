package tv.trakt.trakt.core.comments.usecases

import tv.trakt.trakt.common.data.remote.CommentsRemoteSource
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.TraktId

internal class GetCommentUseCase(
    private val remoteSource: CommentsRemoteSource,
) {
    suspend fun getComment(commentId: TraktId): Comment {
        return Comment.fromDto(remoteSource.getComment(commentId))
    }
}
