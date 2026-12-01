package tv.trakt.trakt.core.today.overview.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import java.time.LocalDate
import java.time.LocalTime

private const val MORNING_START = 5
private const val AFTERNOON_START = 12
private const val EVENING_START = 18
private const val NIGHT_START = 23

internal enum class TodayDayPart {
    Morning,
    Afternoon,
    Evening,
    Night,
    ;

    companion object {
        fun of(time: LocalTime): TodayDayPart {
            val hour = time.hour
            return when {
                hour >= NIGHT_START || hour < MORNING_START -> Night
                hour >= EVENING_START -> Evening
                hour >= AFTERNOON_START -> Afternoon
                else -> Morning
            }
        }
    }
}

@Immutable
internal data class TodayFeedSection(
    val key: String,
    val part: TodayDayPart,
    val day: LocalDate,
    val entries: ImmutableList<TodayPersonAction>,
)
