package tv.trakt.trakt.core.summary.awards.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.awards.AwardEntry
import kotlin.math.abs
import kotlin.math.max

@Immutable
internal data class AwardTimeline(
    val start: Int,
    val ticks: ImmutableList<Tick>,
    val years: ImmutableList<Year>,
    val milestones: ImmutableList<Milestone>,
    val winLabels: ImmutableList<WinLabel>,
    val decadeMarks: ImmutableList<Float>,
) {
    val isScrubbable: Boolean
        get() = milestones.isEmpty()

    @Immutable
    data class Tick(
        val year: Int,
        val x: Float,
        val isNow: Boolean,
    )

    @Immutable
    data class Year(
        val year: Int,
        val x: Float,
        val isWon: Boolean,
        val entries: ImmutableList<AwardEntry>,
    )

    @Immutable
    data class Milestone(
        val entry: AwardEntry,
        val x: Float,
        val isBelow: Boolean,
    )

    @Immutable
    data class WinLabel(
        val year: Int,
        val x: Float,
        val isLow: Boolean,
    )

    fun nearestYear(x: Float): Year? = years.minByOrNull { abs(it.x - x) }

    companion object {
        private const val AXIS_INSET = 0.04F
        private const val AXIS_SPAN = 0.92F
        private const val EDGE_GAP = 0.1F
        private const val MILESTONE_LIMIT = 2
        private const val TICK_CLEARANCE = 0.05F
        private const val DECADE = 10

        fun from(
            entries: List<AwardEntry>,
            careerStart: Int?,
            nowYear: Int,
        ): AwardTimeline {
            val entryYears = entries.map { it.year }
            val careerYear = (entryYears + (careerStart ?: nowYear)).min()
            val firstAward = entryYears.minOrNull() ?: nowYear
            val lastAward = entryYears.maxOrNull() ?: nowYear
            val start = Math.floorDiv(firstAward, DECADE) * DECADE
            val end = max(lastAward, minOf(Math.floorDiv(lastAward, DECADE) * DECADE + DECADE, nowYear))
            val range = max(end - start, 1)
            val toX = { year: Int -> AXIS_INSET + (year - start).toFloat() / range * AXIS_SPAN }

            val milestones = entries
                .takeIf { it.size <= MILESTONE_LIMIT }
                .orEmpty()
                .sortedBy { it.year }
                .mapIndexed { index, entry ->
                    Milestone(entry = entry, x = toX(entry.year), isBelow = index > 0)
                }

            val belowX = milestones.firstOrNull { it.isBelow }?.x

            val ticks = (listOf(start) + decades(start, end, range) + end)
                .distinct()
                .map { Tick(year = it, x = toX(it), isNow = it == end && end == nowYear) }
                .filter { belowX == null || abs(it.x - belowX) > TICK_CLEARANCE }

            val years = entries
                .groupBy { it.year }
                .toSortedMap()
                .map { (year, items) ->
                    val sorted = items.sortedByDescending { it.won == true }
                    Year(
                        year = year,
                        x = toX(year),
                        isWon = sorted.any { it.won == true },
                        entries = sorted.toImmutableList(),
                    )
                }

            val winLabels = when {
                milestones.isNotEmpty() -> {
                    emptyList()
                }
                else -> {
                    years
                        .filter { it.isWon }
                        .mapIndexed { index, year -> WinLabel(year = year.year, x = year.x, isLow = index % 2 == 1) }
                }
            }

            return AwardTimeline(
                start = careerYear,
                ticks = ticks.toImmutableList(),
                years = years.toImmutableList(),
                milestones = milestones.toImmutableList(),
                winLabels = winLabels.toImmutableList(),
                decadeMarks = (Math.floorDiv(start + DECADE - 1, DECADE)..Math.floorDiv(end, DECADE))
                    .map { toX(it * DECADE) }
                    .toImmutableList(),
            )
        }

        private fun decades(
            start: Int,
            end: Int,
            range: Int,
        ): List<Int> {
            val first = Math.floorDiv(start + DECADE - 1, DECADE)
            val last = Math.floorDiv(end, DECADE)
            return (first..last)
                .map { it * DECADE }
                .filter {
                    (it - start).toFloat() / range > EDGE_GAP && (end - it).toFloat() / range > EDGE_GAP
                }
        }
    }
}
