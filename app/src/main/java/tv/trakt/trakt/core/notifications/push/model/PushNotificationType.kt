package tv.trakt.trakt.core.notifications.push.model

import tv.trakt.trakt.core.notifications.TraktNotificationChannel
import tv.trakt.trakt.core.notifications.TraktNotificationChannel.SocialCollaborations
import tv.trakt.trakt.core.notifications.TraktNotificationChannel.SocialComments
import tv.trakt.trakt.core.notifications.TraktNotificationChannel.SocialFollowers
import tv.trakt.trakt.core.notifications.TraktNotificationChannel.SocialReactions

/**
 * Server push types (`data.type`). The server sends [channel] as `android.notification.channel_id`
 * so background pushes land in the same channel as foreground ones.
 */
internal enum class PushNotificationType(
    val value: String,
    val channel: TraktNotificationChannel,
) {
    NewFollower("new_follower_payload", SocialFollowers),
    NewFollowerRequest("new_follower_request_payload", SocialFollowers),
    CommentMention("comment_mention_payload", SocialComments),
    CommentReply("comment_reply_payload", SocialComments),
    CommentReaction("comment_like_payload", SocialReactions),
    ListComment("list_comment_payload", SocialComments),
    ListReaction("list_like_payload", SocialReactions),
    PendingCollaboration("pending_collaboration_payload", SocialCollaborations),
    ;

    companion object {
        fun fromValue(value: String?): PushNotificationType? {
            return entries.firstOrNull { it.value == value }
        }
    }
}
