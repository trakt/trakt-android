package tv.trakt.trakt.core.today.overview.model

internal enum class TodayGrouping(
    val value: String,
) {
    Title("title"),
    Person("person"),
    Time("time"),
}
