package tv.trakt.trakt.common.core.comments.usecases

import io.ktor.client.plugins.ResponseException
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import tv.trakt.trakt.common.data.remote.CommentsRemoteSource
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.model.reactions.Reaction
import tv.trakt.trakt.common.model.reactions.ReactionsSummary

class GetCommentReactionsUseCase(
    private val remoteSource: CommentsRemoteSource,
) {
    suspend fun getReactions(commentId: Int): ReactionsSummary {
        val remoteReactions = try {
            remoteSource.getCommentReactions(commentId)
        } catch (error: ResponseException) {
            if (error.response.status.value != HTTP_ERROR_NOT_FOUND) throw error
            return ReactionsSummary(reactionsCount = 0, distribution = persistentMapOf())
        }
        return ReactionsSummary(
            reactionsCount = remoteReactions.reactionCount,
            distribution = remoteReactions.distribution
                .mapNotNull { (type, count) -> Reaction.fromValue(type)?.let { it to count } }
                .toMap()
                .toImmutableMap(),
        )
    }
}
