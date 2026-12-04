package tv.trakt.trakt.common.model.awards

enum class AwardCeremonyKey(
    val slug: String,
) {
    Oscars("oscars"),
    GoldenGlobes("golden-globes"),
    Emmys("emmys"),
    EmmysCreativeArts("emmys-creative-arts"),
    Cannes("cannes"),
    Venice("venice"),
    Berlin("berlin"),
    Other("other"),
    ;

    val isFestival: Boolean
        get() = this == Cannes || this == Venice || this == Berlin

    companion object {
        fun fromSlug(slug: String): AwardCeremonyKey {
            return entries.firstOrNull { it.slug == slug } ?: Other
        }
    }
}
