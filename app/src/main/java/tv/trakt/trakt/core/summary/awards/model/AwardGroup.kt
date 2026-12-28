package tv.trakt.trakt.core.summary.awards.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.awards.AwardCeremonyKey
import tv.trakt.trakt.common.model.awards.AwardEntry

@Immutable
internal data class AwardGroup(
    val id: String,
    val key: AwardCeremonyKey,
    val name: String,
    val entries: ImmutableList<AwardNomination>,
    val decade: Int? = null,
) {
    val wins: Int
        get() = entries.count { it.entry.won == true }

    val nominations: Int
        get() = entries.size

    val years: List<Int>
        get() = entries.map { it.entry.year }.distinct().sortedDescending()

    val edition: Int?
        get() = entries.firstOrNull()?.entry?.edition

    val isPending: Boolean
        get() = entries.all { it.entry.won == null }

    companion object {
        fun fromEntries(entries: List<AwardEntry>): List<AwardGroup> {
            return entries
                .groupBy { it.ceremonySlug }
                .map { (slug, items) ->
                    AwardGroup(
                        id = slug,
                        key = items.first().ceremony,
                        name = items.first().ceremonyName,
                        entries = AwardNomination.fromEntries(items).toImmutableList(),
                    )
                }
                .sortedBy { it.key.ordinal }
        }

        fun fromDecades(entries: List<AwardEntry>): List<AwardGroup> {
            return entries
                .sortedByDescending { it.year }
                .groupBy { it.year / DECADE * DECADE }
                .map { (decade, items) ->
                    AwardGroup(
                        id = "decade-$decade",
                        key = AwardCeremonyKey.Other,
                        name = decade.toString(),
                        entries = AwardNomination.fromEntries(items).toImmutableList(),
                        decade = decade,
                    )
                }
        }

        private const val DECADE = 10
    }
}
