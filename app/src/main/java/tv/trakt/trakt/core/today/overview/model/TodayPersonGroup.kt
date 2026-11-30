package tv.trakt.trakt.core.today.overview.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.model.User
import java.time.Instant

/** Everything one followed user did, newest first. */
@Immutable
internal data class TodayPersonGroup(
    val user: User,
    val actions: ImmutableList<TodayPersonAction>,
    val latestAt: Instant,
) {
    val key: String
        get() = "person-${user.ids.trakt.value}"

    val latest: TodayPersonAction?
        get() = actions.firstOrNull()

    val titleCount: Int
        get() = actions.distinctBy { it.media.key }.size
}
