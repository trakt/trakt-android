package tv.trakt.trakt.core.summary.ui.people

import tv.trakt.trakt.resources.R

internal enum class PeopleMode(
    val displayRes: Int,
    val iconRes: Int,
) {
    Cast(R.string.drawer_meta_info_cast, R.drawable.ic_cast),
    Supporting(R.string.header_supporting_cast, R.drawable.ic_cast),
    Crew(R.string.drawer_meta_info_crew, R.drawable.ic_crew),
}
