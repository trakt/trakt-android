package tv.trakt.trakt.core.profile.sections.library.model

import androidx.annotation.StringRes
import tv.trakt.trakt.resources.R

enum class LibraryFilter(
    val value: String,
    val requestValue: String,
    @param:StringRes val displayRes: Int,
) {
    Digital("plex", "digital", R.string.translated_value_library_digital),
    Custom("other", "other", R.string.translated_value_library_custom),
}
