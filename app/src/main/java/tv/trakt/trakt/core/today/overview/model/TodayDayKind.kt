package tv.trakt.trakt.core.today.overview.model

internal enum class TodayDayKind(
    val value: String,
) {
    Today("today"),
    Yesterday("yesterday"),
    Week("week"),
}
