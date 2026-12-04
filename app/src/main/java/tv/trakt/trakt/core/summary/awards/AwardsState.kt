package tv.trakt.trakt.core.summary.awards

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.core.summary.awards.model.AwardBadge
import tv.trakt.trakt.core.summary.awards.model.AwardGroup

@Immutable
internal data class AwardsState(
    val mediaType: MediaType = MediaType.Movie,
    val enabled: Boolean = false,
    val groups: ImmutableList<AwardGroup> = persistentListOf(),
    val loading: LoadingState = LoadingState.Idle,
) {
    val visible: Boolean
        get() = enabled && groups.isNotEmpty()

    val badge: AwardBadge?
        get() = AwardBadge.from(groups)
}
