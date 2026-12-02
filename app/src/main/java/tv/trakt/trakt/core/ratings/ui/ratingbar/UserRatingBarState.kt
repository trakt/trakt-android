package tv.trakt.trakt.core.ratings.ui.ratingbar

import androidx.compose.runtime.Immutable

@Immutable
internal data class UserRatingBarState(
    val tutorialDone: Boolean = false,
)
