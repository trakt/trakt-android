package tv.trakt.trakt.core.summary.awards.model

import tv.trakt.trakt.common.model.TraktId

internal sealed interface AwardsTarget {
    data class Movie(
        val id: TraktId,
    ) : AwardsTarget

    data class Show(
        val id: TraktId,
    ) : AwardsTarget

    data class Person(
        val id: String,
    ) : AwardsTarget
}
