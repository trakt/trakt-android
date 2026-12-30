package tv.trakt.trakt.core.people.follow.model

import tv.trakt.trakt.helpers.collapsing.model.CollapsingKey

internal enum class SuggestedPeopleSource(
    val analyticsName: String,
    val collapsingKey: CollapsingKey,
) {
    Profile(
        analyticsName = "profile-suggested-people",
        collapsingKey = CollapsingKey.ProfileCastCrew,
    ),
    CastCrew(
        analyticsName = "cast-crew-suggested-people",
        collapsingKey = CollapsingKey.CastCrewSuggested,
    ),
}
