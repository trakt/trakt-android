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
    val entries: ImmutableList<AwardEntry>,
) {
    val wins: Int
        get() = entries.count { it.won == true }

    val nominations: Int
        get() = entries.size

    val years: List<Int>
        get() = entries.map { it.year }.distinct().sortedDescending()

    val edition: Int?
        get() = entries.firstOrNull()?.edition

    val isPending: Boolean
        get() = entries.all { it.won == null }

    companion object {
        fun fromEntries(entries: List<AwardEntry>): List<AwardGroup> {
            return entries
                .groupBy { it.ceremonySlug }
                .map { (slug, items) ->
                    AwardGroup(
                        id = slug,
                        key = items.first().ceremony,
                        name = items.first().ceremonyName,
                        entries = items.toImmutableList(),
                    )
                }
                .sortedBy { it.key.ordinal }
        }
    }
}
