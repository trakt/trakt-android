package tv.trakt.trakt.core.summary.shows.features.seasons.model

import tv.trakt.trakt.core.summary.ui.DetailsTab
import tv.trakt.trakt.resources.R

internal enum class SeasonsMode(
    override val displayRes: Int,
    override val onIcon: Int,
    override val offIcon: Int,
) : DetailsTab {
    Episodes(R.string.tab_text_seasons_episodes, R.drawable.ic_play, R.drawable.ic_play),
    Info(R.string.tab_text_seasons_info, R.drawable.ic_info, R.drawable.ic_info),
    Reviews(R.string.tab_text_seasons_reviews, R.drawable.ic_comment, R.drawable.ic_comment),
}
