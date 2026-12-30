package tv.trakt.trakt.core.today.overview

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.nowLocal
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import tv.trakt.trakt.core.today.overview.model.TodayGrouping
import tv.trakt.trakt.core.today.overview.model.TodayOverview
import tv.trakt.trakt.core.today.overview.model.TodayRange
import java.time.ZonedDateTime

private const val QUIET_ACTION_COUNT = 4

@Immutable
internal data class TodayOverviewState(
    val now: ZonedDateTime = nowLocal(),
    val day: TodayDayKind = TodayDayKind.Today,
    val grouping: TodayGrouping = TodayGrouping.Title,
    val overview: TodayOverview? = null,
    val watchedKeys: ImmutableSet<String> = persistentSetOf(),
    val dayCounts: ImmutableMap<TodayDayKind, Int>? = null,
    val loading: LoadingState = LoadingState.Idle,
    val navigateShow: TraktId? = null,
    val navigateMovie: TraktId? = null,
    val navigateEpisode: Pair<TraktId, Episode>? = null,
    val comment: Comment? = null,
) {
    val range: TodayRange = TodayRange.forDay(day, now)

    val isLoading: Boolean = loading != LoadingState.Done

    val isFirstLoad: Boolean = isLoading && overview?.isEmpty != false

    val isEmpty: Boolean = !isLoading && overview?.isEmpty != false

    /** A slow day so far, so the page offers yesterday. */
    val isQuiet: Boolean = !isLoading &&
        day == TodayDayKind.Today &&
        (overview?.actionCount ?: 0) in 1 until QUIET_ACTION_COUNT
}
