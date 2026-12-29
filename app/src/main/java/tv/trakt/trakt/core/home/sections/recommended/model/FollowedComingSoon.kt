package tv.trakt.trakt.core.home.sections.recommended.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.recommended.RecommendedItem

private const val MAX_TITLES_BEFORE_FOLLOW_CARD = 2

/**
 * Upcoming titles from followed people, with those people under each item's key.
 * [hasFollowCard] tells whether the card that opens Cast & crew belongs in the same list.
 */
@Immutable
internal data class FollowedComingSoon(
    val items: ImmutableList<RecommendedItem> = persistentListOf(),
    val people: ImmutableMap<String, ImmutableList<Person>> = persistentMapOf(),
    val hasFollowCard: Boolean = false,
) {
    fun withRecommended(recommended: List<RecommendedItem>): ImmutableList<RecommendedItem> {
        return (items + recommended.filterNot { it.key in people }).toImmutableList()
    }

    fun followCardIndex(items: List<RecommendedItem>): Int {
        return items
            .take(MAX_TITLES_BEFORE_FOLLOW_CARD)
            .count { it.key in people }
    }
}
