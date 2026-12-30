package tv.trakt.trakt.core.summary.people.helpers

import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.summary.people.model.PersonCreditItem

internal fun Iterable<PersonCreditItem>.showEpisodesCount(showId: TraktId): Int? {
    return filterIsInstance<PersonCreditItem.ShowItem>()
        .filter { it.id == showId }
        .maxOfOrNull { it.episodesCount }
        ?.takeIf { it > 0 }
}
