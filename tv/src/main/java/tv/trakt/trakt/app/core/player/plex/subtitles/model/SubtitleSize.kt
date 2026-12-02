package tv.trakt.trakt.app.core.player.plex.subtitles.model

enum class SubtitleSize(
    val scale: Float,
) {
    Small(0.5f),
    Smaller(0.75f),
    Default(1f),
    Bigger(1.25f),
    Big(1.5f),
}
