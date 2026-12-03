package tv.trakt.trakt.common.core.comments.usecases

import kotlinx.collections.immutable.toImmutableMap
import tv.trakt.trakt.common.data.remote.CommentsRemoteSource
import tv.trakt.trakt.common.model.reactions.Reaction
import tv.trakt.trakt.common.model.reactions.ReactionsSummary

class GetCommentReactionsUseCase(
    private val remoteSource: CommentsRemoteSource,
) {
    suspend fun getReactions(commentId: Int): ReactionsSummary {
        val remoteReactions = remoteSource.getCommentReactions(commentId)
        return ReactionsSummary(
            reactionsCount = remoteReactions.reactionCount,
            distribution = remoteReactions.distribution
                .mapNotNull { (type, count) -> Reaction.fromValue(type)?.let { it to count } }
                .toMap()
                .toImmutableMap(),
        )
    }
}
