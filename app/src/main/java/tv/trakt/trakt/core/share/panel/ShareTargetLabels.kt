package tv.trakt.trakt.core.share.panel

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.model.toEpisodeShareTarget
import tv.trakt.trakt.core.share.model.toSeasonShareTarget
import tv.trakt.trakt.resources.R

@Composable
internal fun Show.episodeShareTarget(
    episode: Episode,
    source: String,
): ShareTarget {
    val number = stringResource(
        R.string.episode_footer_season_episode,
        episode.season,
        episode.number,
    )
    return toEpisodeShareTarget(
        season = episode.season,
        episode = episode.number,
        label = "$title • $number",
        source = source,
    )
}

@Composable
internal fun Show.seasonShareTarget(
    season: Season,
    source: String,
): ShareTarget {
    val number = when {
        season.isSpecial -> stringResource(R.string.text_season_specials)
        else -> stringResource(R.string.text_season_number, season.number)
    }
    return toSeasonShareTarget(
        season = season.number,
        label = stringResource(R.string.text_season_activity, number, title),
        source = source,
    )
}
