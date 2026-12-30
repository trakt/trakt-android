package tv.trakt.trakt.core.summary.shows.features.actors

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.core.summary.credits.model.CastOrCrew

@Immutable
internal data class ShowActorsState(
    val people: CastOrCrew? = null,
    val loading: LoadingState = LoadingState.Idle,
    val error: Exception? = null,
    val collapsed: Boolean? = null,
    val spoilersHidden: Boolean = false,
)
