package tv.trakt.trakt.core.comments.model

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.User

@Immutable
internal data class CommentMention(
    val name: String,
    val href: String,
    val detail: String? = null,
    val group: Group = Group.Cast,
    val user: User? = null,
    val imageUrl: String? = null,
) {
    enum class Group {
        Thread,
        Friends,
        Cast,
    }

    val searchText: String = listOfNotNull(name, user?.username, user?.name).joinToString(" ")
}
