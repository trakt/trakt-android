package tv.trakt.trakt.core.summary.movies.features.actors

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.core.summary.credits.model.CastOrCrew

@Immutable
internal data class MovieActorsState(
    val people: CastOrCrew? = null,
    val loading: LoadingState = LoadingState.Idle,
    val collapsed: Boolean? = null,
    val error: Exception? = null,
)
