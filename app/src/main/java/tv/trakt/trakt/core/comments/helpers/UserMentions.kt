package tv.trakt.trakt.core.comments.helpers

import tv.trakt.trakt.common.Config.WEB_V3_BASE_URL
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.comments.model.CommentMention

private const val PROFILE_URL = "${WEB_V3_BASE_URL}profile/"
private const val CLOSED_ACCOUNT_MARKER = "-deleted-"

private val taggableName = Regex("^[A-Za-z0-9_](?:[A-Za-z0-9_.-]*[A-Za-z0-9_])?$")

internal fun User.toUserMention(group: CommentMention.Group): CommentMention? {
    val slug = ids.slug.value
    if (slug.isBlank() || username.contains(CLOSED_ACCOUNT_MARKER)) return null

    return CommentMention(
        name = "@${if (taggableName.matches(username)) username else slug}",
        href = "$PROFILE_URL$slug",
        detail = name?.ifBlank { null },
        group = group,
        user = this,
    )
}

internal fun hasUserTag(text: String): Boolean {
    return text.contains("]($PROFILE_URL")
}
