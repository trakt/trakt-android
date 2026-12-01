package tv.trakt.trakt.core.today.overview.model

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

@Keep
@Serializable
internal enum class TodayDayKind(
    val value: String,
) {
    Today("today"),
    Yesterday("yesterday"),
    Week("week"),
}
