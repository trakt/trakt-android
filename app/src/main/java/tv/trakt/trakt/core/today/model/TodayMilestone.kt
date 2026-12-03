package tv.trakt.trakt.core.today.model

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.EpisodeType

@Immutable
internal data class TodayMilestone(
    val type: Type,
    val season: Int,
) {
    enum class Type {
        SeasonStart,
        SeasonEnd,
        SeriesStart,
        SeriesEnd,
    }

    companion object {
        fun fromEpisode(episode: Episode): TodayMilestone? {
            val season = episode.season
            val isPilot = season == 1 && episode.number == 1

            val type = when (episode.type) {
                EpisodeType.SeriesFinale -> Type.SeriesEnd
                EpisodeType.SeasonFinale -> Type.SeasonEnd
                EpisodeType.SeriesPremiere -> Type.SeriesStart
                EpisodeType.SeasonPremiere -> if (isPilot) Type.SeriesStart else Type.SeasonStart
                EpisodeType.MidSeasonPremiere,
                EpisodeType.MidSeasonFinale,
                null,
                -> if (isPilot) Type.SeriesStart else null
            } ?: return null

            return TodayMilestone(type = type, season = season)
        }

        fun strongest(milestones: Iterable<TodayMilestone?>): TodayMilestone? {
            return milestones
                .filterNotNull()
                .maxByOrNull { it.type.ordinal }
        }
    }
}
