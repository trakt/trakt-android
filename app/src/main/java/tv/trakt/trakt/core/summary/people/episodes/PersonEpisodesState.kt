package tv.trakt.trakt.core.summary.people.episodes

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.core.summary.people.model.PersonEpisodeCredit

@Immutable
internal data class PersonEpisodesState(
    val episodes: ImmutableList<PersonEpisodeCredit>? = null,
    val collection: UserCollectionState = UserCollectionState.Default,
    val loading: LoadingState = LoadingState.Idle,
    val error: Exception? = null,
)
