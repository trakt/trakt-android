package tv.trakt.trakt.core.people.follow.model

internal sealed interface FollowPersonMessage {
    val name: String

    val isError: Boolean
        get() = when (this) {
            is Followed, is Unfollowed -> false
            is LimitReached, is FollowFailed, is HideFailed -> true
        }

    data class Followed(
        override val name: String,
    ) : FollowPersonMessage

    data class Unfollowed(
        override val name: String,
    ) : FollowPersonMessage

    data class LimitReached(
        override val name: String,
    ) : FollowPersonMessage

    data class FollowFailed(
        override val name: String,
    ) : FollowPersonMessage

    data class HideFailed(
        override val name: String,
    ) : FollowPersonMessage
}
