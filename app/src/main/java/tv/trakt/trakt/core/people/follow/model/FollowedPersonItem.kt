package tv.trakt.trakt.core.people.follow.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.FollowedPerson
import tv.trakt.trakt.common.model.people.FollowedPersonTitle
import java.time.LocalDate

@Immutable
internal data class FollowedPersonItem(
    val person: Person,
    val nextTitle: FollowedPersonTitle?,
) {
    val id: TraktId
        get() = person.ids.trakt
}

/**
 * Soonest title first, then people whose title has no date, then people with nothing coming up.
 * Expects [titles] in release order.
 */
internal fun List<FollowedPerson>.sortedByNextTitle(
    titles: List<FollowedPersonTitle>,
): ImmutableList<FollowedPersonItem> {
    val nextTitles = buildMap {
        titles.forEach { title ->
            title.people.forEach { putIfAbsent(it.ids.trakt, title) }
        }
    }

    return map { FollowedPersonItem(person = it.person, nextTitle = nextTitles[it.id]) }
        .sortedWith(
            compareBy<FollowedPersonItem> { it.nextTitle == null }
                .thenBy { it.nextTitle?.releaseDate ?: LocalDate.MAX },
        )
        .toImmutableList()
}
