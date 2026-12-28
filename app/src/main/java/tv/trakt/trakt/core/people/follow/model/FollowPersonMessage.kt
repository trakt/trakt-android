package tv.trakt.trakt.core.people.follow.model

internal sealed interface FollowPersonMessage {
    val name: String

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
