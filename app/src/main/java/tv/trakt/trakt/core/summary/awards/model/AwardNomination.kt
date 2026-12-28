package tv.trakt.trakt.core.summary.awards.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.awards.AwardEntry

@Immutable
internal data class AwardNomination(
    val entry: AwardEntry,
    val recipients: ImmutableList<AwardEntry>,
) {
    val isShared: Boolean
        get() = recipients.size > 1

    private data class SharedAward(
        val ceremonySlug: String,
        val category: String,
        val year: Int,
        val won: Boolean?,
    )

    companion object {
        private val ActingCategory = Regex("\\bAct(?:or|ress)\\b")

        fun fromEntries(entries: List<AwardEntry>): List<AwardNomination> {
            return entries
                .withIndex()
                .groupBy { (index, entry) -> sharedAward(entry) ?: index }
                .values
                .map { items ->
                    AwardNomination(
                        entry = items.first().value,
                        recipients = items.map { it.value }.toImmutableList(),
                    )
                }
        }

        private fun sharedAward(entry: AwardEntry): SharedAward? {
            if (entry.personName == null || ActingCategory.containsMatchIn(entry.category)) return null

            return SharedAward(
                ceremonySlug = entry.ceremonySlug,
                category = entry.category,
                year = entry.year,
                won = entry.won,
            )
        }
    }
}
