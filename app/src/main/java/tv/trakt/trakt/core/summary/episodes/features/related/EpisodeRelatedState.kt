package tv.trakt.trakt.core.summary.episodes.features.related

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.core.summary.related.model.RelatedMode

@Immutable
internal data class EpisodeRelatedState(
    val items: ImmutableList<Show>? = null,
    val collection: UserCollectionState = UserCollectionState.Default,
    val loading: LoadingState = LoadingState.Idle,
    val error: Exception? = null,
    val mode: RelatedMode? = null,
    val collapsed: Boolean? = null,
)
