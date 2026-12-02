package tv.trakt.trakt.common.model

import androidx.annotation.StringRes
import tv.trakt.trakt.resources.R

enum class EpisodeType(
    val value: String,
    @param:StringRes val stringRes: Int,
) {
    SeriesPremiere("series_premiere", R.string.tag_text_series_premiere),
    SeriesFinale("series_finale", R.string.tag_text_series_finale),
    SeasonPremiere("season_premiere", R.string.tag_text_season_premiere),
    SeasonFinale("season_finale", R.string.tag_text_season_finale),
    MidSeasonPremiere("mid_season_premiere", R.string.tag_text_mid_season_premiere),
    MidSeasonFinale("mid_season_finale", R.string.tag_text_mid_season_finale),
    ;

    val isPremiere: Boolean
        get() = this == SeriesPremiere || this == SeasonPremiere

    val isFinale: Boolean
        get() = this == SeriesFinale || this == SeasonFinale

    companion object {
        fun fromValue(value: String): EpisodeType? = entries.find { it.value == value }
    }
}
