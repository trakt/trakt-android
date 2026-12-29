package tv.trakt.trakt.core.comments.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import timber.log.Timber
import tv.trakt.trakt.common.Config.WEB_V3_BASE_URL
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.comments.usecases.GetCommentRepliesUseCase
import tv.trakt.trakt.common.data.remote.EpisodesRemoteSource
import tv.trakt.trakt.common.data.remote.MoviesRemoteSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.data.remote.UserSocialRemoteSource
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.comments.helpers.toUserMention
import tv.trakt.trakt.core.comments.model.CommentMention
import tv.trakt.trakt.core.comments.model.MentionSource

internal class GetCommentMentionsUseCase(
    private val moviesSource: MoviesRemoteSource,
    private val showsSource: ShowsRemoteSource,
    private val episodesSource: EpisodesRemoteSource,
    private val socialSource: UserSocialRemoteSource,
    private val getCommentUseCase: GetCommentUseCase,
    private val getRepliesUseCase: GetCommentRepliesUseCase,
    private val sessionManager: SessionManager,
) {
    suspend fun getMentions(
        source: MentionSource?,
        thread: Comment? = null,
    ): ImmutableList<CommentMention> {
        return coroutineScope {
            val castAsync = async { loadOrEmpty { getCast(source) } }
            val friendsAsync = async { loadOrEmpty { getFriends() } }
            val membersAsync = async { getThreadMembers(thread) }

            val friends = friendsAsync.await()
            val friendsById = friends.associateBy { it.ids.trakt }
            val members = membersAsync.await().map { friendsById[it.ids.trakt] ?: it }

            val mentions = members.mapNotNull { it.toUserMention(CommentMention.Group.Thread) } +
                friends.mapNotNull { it.toUserMention(CommentMention.Group.Friends) } +
                castAsync.await()

            mentions
                .distinctBy { it.href }
                .toImmutableList()
        }
    }

    private suspend fun getFriends(): List<User> {
        return socialSource.getFriends(
            userId = "me",
            extended = "full,vip",
        ).map { User.fromDto(it) }
    }

    private suspend fun getThreadMembers(thread: Comment?): List<User> {
        if (thread == null) return emptyList()

        val rootId = if (thread.parentId > 0) thread.parentId else thread.id
        val root = when (rootId) {
            thread.id -> thread
            else -> loadOrEmpty { listOf(getCommentUseCase.getComment(rootId.toTraktId())) }.firstOrNull() ?: thread
        }
        val replies = loadOrEmpty { getRepliesUseCase.getCommentReplies(rootId) }
        val currentUserId = sessionManager.getProfile()?.ids?.trakt

        return (listOf(root) + replies.sortedByDescending { it.createdAt })
            .map { it.user }
            .distinctBy { it.ids.trakt }
            .filter { it.ids.trakt != currentUserId }
    }

    private suspend fun getCast(source: MentionSource?): List<CommentMention> {
        val castCrew = when (source) {
            is MentionSource.Movie -> {
                moviesSource.getCastCrew(source.movieId)
            }
            is MentionSource.Show -> {
                showsSource.getCastCrew(source.showId)
            }
            is MentionSource.Episode -> {
                episodesSource.getCastCrew(
                    showId = source.showId,
                    season = source.season,
                    episode = source.episode,
                )
            }
            null -> {
                return emptyList()
            }
        }

        return (castCrew.cast ?: emptyList())
            .distinctBy { it.person.ids.trakt }
            .map { member ->
                CommentMention(
                    name = member.person.name,
                    href = "${WEB_V3_BASE_URL}people/${member.person.ids.slug}",
                    detail = member.characters.firstOrNull { it.isNotBlank() },
                    imageUrl = Images
                        .forPerson(member.person.ids.trakt.toTraktId())
                        .getHeadshotUrl(Images.Size.Thumb),
                )
            }
    }

    private suspend fun <T> loadOrEmpty(load: suspend () -> List<T>): List<T> {
        return try {
            load()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            emptyList()
        }
    }
}
