package tv.trakt.trakt.core.today.overview.model

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.core.today.model.TodayFriendAction

@Immutable
internal data class TodayPersonAction(
    val action: TodayFriendAction,
    val media: TodayMedia,
) {
    val key: String
        get() = action.key
}
