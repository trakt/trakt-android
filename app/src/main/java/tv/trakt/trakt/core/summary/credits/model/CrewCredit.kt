package tv.trakt.trakt.core.summary.credits.model

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.CrewPerson
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole

@Immutable
internal data class CrewCredit(
    val crew: CrewPerson,
    val firstRole: PersonCreditsRole,
)
