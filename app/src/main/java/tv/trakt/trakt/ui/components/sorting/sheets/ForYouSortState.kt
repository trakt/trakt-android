package tv.trakt.trakt.ui.components.sorting.sheets

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.User

@Immutable
internal data class ForYouSortState(
    val user: User? = null,
)
