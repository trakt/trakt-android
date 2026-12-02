package tv.trakt.trakt.core.reactions.usecases

import android.content.Context
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.model.reactions.Reaction
import tv.trakt.trakt.core.reactions.data.ReactionSource
import tv.trakt.trakt.core.reactions.data.work.DeleteReactionWorker
import tv.trakt.trakt.core.reactions.data.work.PostReactionWorker

internal class ScheduleCommentReactionUseCase(
    private val appContext: Context,
) {
    fun post(
        commentId: Int,
        reaction: Reaction,
        source: ReactionSource,
        origin: ChangeOrigin? = null,
    ) {
        PostReactionWorker.scheduleOneTime(
            appContext = appContext,
            commentId = commentId,
            reaction = reaction,
            source = source,
            origin = origin,
        )
    }

    fun delete(
        commentId: Int,
        source: ReactionSource,
        origin: ChangeOrigin? = null,
    ) {
        DeleteReactionWorker.scheduleOneTime(
            appContext = appContext,
            commentId = commentId,
            source = source,
            origin = origin,
        )
    }
}
