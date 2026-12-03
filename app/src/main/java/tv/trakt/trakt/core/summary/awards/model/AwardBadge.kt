package tv.trakt.trakt.core.summary.awards.model

import tv.trakt.trakt.common.model.awards.AwardCeremonyKey

internal data class AwardBadge(
    val ceremony: AwardCeremonyKey,
    val wins: Int,
    val nominations: Int,
) {
    companion object {
        private val WinPriority = listOf(
            AwardCeremonyKey.Oscars,
            AwardCeremonyKey.GoldenGlobes,
            AwardCeremonyKey.Emmys,
            AwardCeremonyKey.EmmysCreativeArts,
            AwardCeremonyKey.Cannes,
            AwardCeremonyKey.Venice,
            AwardCeremonyKey.Berlin,
            AwardCeremonyKey.Other,
        )

        fun from(groups: List<AwardGroup>): AwardBadge? {
            val pick = WinPriority
                .firstNotNullOfOrNull { key -> groups.firstOrNull { it.key == key && it.wins > 0 } }
                ?: groups.firstOrNull()
                ?: return null
            return AwardBadge(
                ceremony = pick.key,
                wins = pick.wins,
                nominations = pick.nominations,
            )
        }
    }
}
