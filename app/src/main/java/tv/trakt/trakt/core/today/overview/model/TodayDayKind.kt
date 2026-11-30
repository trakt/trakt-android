package tv.trakt.trakt.core.today.overview.model

import kotlinx.serialization.Serializable

@Serializable
internal enum class TodayDayKind(
    val value: String,
) {
    Today("today"),
    Yesterday("yesterday"),
    Week("week"),
}
