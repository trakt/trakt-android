package tv.trakt.trakt.common.model.globalfilter

enum class RatingSource(
    val apiKey: String,
) {
    Trakt("ratings"),
    Imdb("imdb_ratings"),
    RottenTomatoes("rt_meters"),
    RottenTomatoesAudience("rt_user_meters"),
}
