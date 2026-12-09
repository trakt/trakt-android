package tv.trakt.trakt.core.today.overview.model

import androidx.compose.runtime.Immutable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val WEEK_LENGTH = 7L

private val TodayWindow = Duration.ofHours(24)

@Immutable
internal data class TodayRange(
    val start: Instant,
    val end: Instant,
    val isRolling: Boolean,
) {
    /** The window to request, or null to use the API's own rolling Today window. */
    val window: ClosedRange<Instant>?
        get() = if (isRolling) null else start..end

    companion object {
        fun forDay(
            day: TodayDayKind,
            now: ZonedDateTime,
        ): TodayRange {
            return when (day) {
                TodayDayKind.Today -> {
                    rolling(now)
                }
                TodayDayKind.Yesterday -> {
                    fullDay(now.toLocalDate().minusDays(1), now.zone)
                }
                TodayDayKind.Week -> {
                    TodayRange(
                        start = now.toLocalDate().minusDays(WEEK_LENGTH - 1).atStartOfDay(now.zone).toInstant(),
                        end = now.toInstant(),
                        isRolling = false,
                    )
                }
            }
        }

        fun activityRanges(
            day: TodayDayKind,
            now: ZonedDateTime,
        ): List<TodayRange> {
            return when (day) {
                TodayDayKind.Week -> listOf(rolling(now)) + previousDays(now)
                else -> listOf(forDay(day, now))
            }
        }

        fun countRanges(
            day: TodayDayKind,
            now: ZonedDateTime,
        ): List<TodayRange> {
            return when (day) {
                TodayDayKind.Week -> {
                    val startOfToday = TodayRange(
                        start = now.toLocalDate().atStartOfDay(now.zone).toInstant(),
                        end = now.toInstant(),
                        isRolling = false,
                    )
                    listOf(startOfToday) + previousDays(now)
                }
                else -> {
                    listOf(forDay(day, now))
                }
            }
        }

        private fun rolling(now: ZonedDateTime): TodayRange {
            val end = now.toInstant()
            return TodayRange(
                start = end.minus(TodayWindow),
                end = end,
                isRolling = true,
            )
        }

        private fun fullDay(
            date: LocalDate,
            zone: ZoneId,
        ): TodayRange {
            return TodayRange(
                start = date.atStartOfDay(zone).toInstant(),
                end = date.atTime(LocalTime.MAX).atZone(zone).toInstant(),
                isRolling = false,
            )
        }

        private fun previousDays(now: ZonedDateTime): List<TodayRange> {
            return (1 until WEEK_LENGTH).map {
                fullDay(now.toLocalDate().minusDays(it), now.zone)
            }
        }
    }
}
