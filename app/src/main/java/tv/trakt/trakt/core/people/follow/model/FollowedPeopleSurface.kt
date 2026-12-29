package tv.trakt.trakt.core.people.follow.model

import tv.trakt.trakt.helpers.collapsing.model.CollapsingKey

internal enum class FollowedPeopleSurface(
    val keepUnfollowed: Boolean,
    val collapsingKey: CollapsingKey,
) {
    Profile(
        keepUnfollowed = false,
        collapsingKey = CollapsingKey.ProfileCastCrew,
    ),
    Manage(
        keepUnfollowed = true,
        collapsingKey = CollapsingKey.ProfileCastCrew,
    ),
}
