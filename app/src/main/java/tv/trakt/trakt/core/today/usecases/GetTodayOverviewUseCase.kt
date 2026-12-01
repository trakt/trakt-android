package tv.trakt.trakt.core.today.usecases

import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import timber.log.Timber
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.local.UserProgressLocalSource
import tv.trakt.trakt.common.data.remote.TodayRemoteSource
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.core.today.data.local.TodayLocalSource
import tv.trakt.trakt.core.today.data.local.TodayOverviewSnapshot
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import tv.trakt.trakt.core.today.overview.model.TodayOverview
import tv.trakt.trakt.core.today.overview.model.TodayRange
import java.time.ZonedDateTime

internal class GetTodayOverviewUseCase(
    private val remoteSource: TodayRemoteSource,
    private val localSource: TodayLocalSource,
    private val progressLocalSource: UserProgressLocalSource,
    private val getForYouUseCase: GetTodayForYouUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    /**
     * Loads the day once per page load, identified by [now], and keeps it for switching back to it
     * and for the stories viewer opened from the Today page.
     */
    suspend fun getOverview(
        day: TodayDayKind,
        now: ZonedDateTime,
    ): TodayOverview {
        val cached = localSource.getOverview(day)?.takeIf { it.loadedAt == now }
        if (cached != null) {
            return TodayOverview.from(
                activities = cached.activities,
                forYou = cached.forYou,
                zone = now.zone,
            )
        }

        return coroutineScope {
            val forYou = async { getForYou(TodayRange.forDay(day, now)) }
            val activities = TodayRange.activityRanges(day, now)
                .map { range -> async { remoteSource.getFollowingActivities(range.window) } }
                .awaitAll()
                .flatten()
                .distinctBy { it.key }
                .let { getLocalizedTitlesUseCase.localizeFollowingActivities(it) }

            localSource.setOverview(
                day = day,
                snapshot = TodayOverviewSnapshot(
                    loadedAt = now,
                    activities = activities,
                    forYou = forYou.await(),
                ),
            )

            TodayOverview.from(
                activities = activities,
                forYou = forYou.await(),
                zone = now.zone,
            )
        }
    }

    /**
     * Refetches only the user's own releases, reusing the stored friend activity of the day.
     * Other cached days are dropped, so switching to them reloads with the change.
     */
    suspend fun refreshForYou(
        day: TodayDayKind,
        now: ZonedDateTime,
    ): TodayOverview {
        val cached = localSource.getOverview(day)?.takeIf { it.loadedAt == now }
            ?: return getOverview(day, now)

        val range = TodayRange.forDay(day, now)
        val forYou = getForYouUseCase.getForYou(window = range.start..range.end)
        val activities = cached.activities

        localSource.retainOverview(day)
        localSource.setOverview(
            day = day,
            snapshot = cached.copy(forYou = forYou),
        )

        return TodayOverview.from(
            activities = activities,
            forYou = forYou,
            zone = now.zone,
        )
    }

    suspend fun getDayCounts(now: ZonedDateTime): ImmutableMap<TodayDayKind, Int> {
        return coroutineScope {
            val rangesByDay = TodayDayKind.entries.associateWith { TodayRange.countRanges(it, now) }
            val counts = rangesByDay.values
                .flatten()
                .distinct()
                .associateWith { range -> async { remoteSource.getFollowingActivitiesCount(range.window) } }

            rangesByDay
                .mapValues { (_, ranges) -> ranges.sumOf { counts.getValue(it).await() } }
                .toImmutableMap()
        }
    }

    suspend fun getWatchedKeys(titles: List<TodayTitleStory>): ImmutableSet<String> {
        return titles
            .map { it.media }
            .filter { media ->
                when (media) {
                    is TodayMedia.MovieMedia -> progressLocalSource.containsMovie(media.ids.trakt)
                    is TodayMedia.ShowMedia -> progressLocalSource.containsShow(media.ids.trakt)
                }
            }
            .map { it.key }
            .toImmutableSet()
    }

    private suspend fun getForYou(range: TodayRange): List<TodayForYouItem> {
        return try {
            getForYouUseCase.getForYou(window = range.start..range.end)
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            emptyList()
        }
    }
}
