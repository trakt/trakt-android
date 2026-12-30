package tv.trakt.trakt.core.comments.features.details

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.comments.usecases.GetCommentUseCase
import java.net.HttpURLConnection.HTTP_NOT_FOUND

internal class CommentDetailsDelegate private constructor(
    private val getCommentUseCase: GetCommentUseCase,
    private val scope: CoroutineScope,
) {
    private val commentState = MutableStateFlow<Comment?>(null)

    private var job: Job? = null

    val comment = commentState.asStateFlow()

    fun open(commentId: TraktId) {
        job?.cancel()
        job = scope.launch {
            try {
                commentState.update { getCommentUseCase.getComment(commentId) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (error.getHttpCode() != HTTP_NOT_FOUND) {
                        Timber.recordError(error)
                    }
                }
            }
        }
    }

    fun clear() {
        job?.cancel()
        commentState.update { null }
    }

    class Factory(
        private val getCommentUseCase: GetCommentUseCase,
    ) {
        fun create(scope: CoroutineScope): CommentDetailsDelegate {
            return CommentDetailsDelegate(
                getCommentUseCase = getCommentUseCase,
                scope = scope,
            )
        }
    }
}
