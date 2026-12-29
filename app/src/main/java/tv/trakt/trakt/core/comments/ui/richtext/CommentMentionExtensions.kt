package tv.trakt.trakt.core.comments.ui.richtext

import tv.trakt.trakt.common.helpers.extensions.interleave
import tv.trakt.trakt.core.comments.model.CommentMention

internal fun List<CommentMention>.toMentionMatches(
    query: String,
    limit: Int = size,
): List<CommentMention> {
    val normalizedQuery = query.trim().lowercase()

    return filter { it.searchText.lowercase().contains(normalizedQuery) }
        .takeEvenly(limit)
}

private fun List<CommentMention>.takeEvenly(limit: Int): List<CommentMention> {
    val picked = groupBy { it.group }.values
        .interleave()
        .take(limit)
        .toSet()

    return filter { it in picked }
}
