package tv.trakt.trakt.core.summary.awards

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.awards.AwardEntry
import tv.trakt.trakt.core.summary.awards.model.AwardBadge
import tv.trakt.trakt.core.summary.awards.model.AwardGroup

@Immutable
internal data class AwardsState(
    val enabled: Boolean = false,
    val entries: ImmutableList<AwardEntry> = persistentListOf(),
    val loading: LoadingState = LoadingState.Idle,
) {
    val groups: ImmutableList<AwardGroup> = AwardGroup.fromEntries(entries).toImmutableList()

    val decades: ImmutableList<AwardGroup> = AwardGroup.fromDecades(entries).toImmutableList()

    val visible: Boolean
        get() = enabled && entries.isNotEmpty()

    val badge: AwardBadge?
        get() = AwardBadge.from(groups)
}
