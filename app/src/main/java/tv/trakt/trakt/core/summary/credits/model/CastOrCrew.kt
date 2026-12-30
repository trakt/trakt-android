package tv.trakt.trakt.core.summary.credits.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.model.CastPerson

@Immutable
internal data class CastOrCrew(
    val cast: ImmutableList<CastPerson> = EmptyImmutableList,
    val crew: ImmutableList<CrewCredit> = EmptyImmutableList,
) {
    val isEmpty: Boolean
        get() = cast.isEmpty() && crew.isEmpty()
}
