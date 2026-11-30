package tv.trakt.trakt.core.today.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import timber.log.Timber
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.FollowingActivity.Target
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.remote.TodayRemoteSource
import tv.trakt.trakt.common.helpers.extensions.nowLocal
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.core.today.data.local.TodayLocalSource
import tv.trakt.trakt.core.today.model.TodayStoryGroup
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayDayKind

internal class GetTodayStoriesUseCase(
    private val remoteSource: TodayRemoteSource,
    private val localSource: TodayLocalSource,
    private val getForYouUseCase: GetTodayForYouUseCase,
    private val getOverviewUseCase: GetTodayOverviewUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
) {
    suspend fun getLocalStories(mode: MediaMode): ImmutableList<TodayStoryGroup> {
        return toStoryGroups(
            forYou = localSource.getForYou(),
            activities = localSource.getActivities(),
            mode = mode,
        )
    }

    /**
     * Stories of the day picked on the Today page, as it last loaded them.
     * The day is refetched when the in-memory snapshot is gone, for example after process death.
     */
    suspend fun getOverviewStories(
        mode: MediaMode,
        day: TodayDayKind,
    ): ImmutableList<TodayStoryGroup> {
        val stored = getStoredOverviewStories(mode)
        if (stored.isNotEmpty()) return stored

        getOverviewUseCase.getOverview(day, nowLocal())
        return getStoredOverviewStories(mode)
    }

    private suspend fun getStoredOverviewStories(mode: MediaMode): ImmutableList<TodayStoryGroup> {
        return toStoryGroups(
            forYou = localSource.getOverviewForYou(),
            activities = localSource.getOverviewActivities(),
            mode = mode,
        )
    }

    suspend fun getStories(mode: MediaMode): ImmutableList<TodayStoryGroup> {
        return coroutineScope {
            val forYou = async { getForYou() }
            val activities = getLocalizedTitlesUseCase.localizeFollowingActivities(
                remoteSource.getFollowingActivities(),
            )

            localSource.setActivities(activities)
            localSource.setForYou(forYou.await())

            toStoryGroups(
                forYou = forYou.await(),
                activities = activities,
                mode = mode,
            )
        }
    }

    /** Refetches only the user's own releases, reusing the stored friend activity. */
    suspend fun refreshForYou(mode: MediaMode): ImmutableList<TodayStoryGroup> {
        val forYou = getForYouUseCase.getForYou()
        localSource.setForYou(forYou)

        return toStoryGroups(
            forYou = forYou,
            activities = localSource.getActivities(),
            mode = mode,
        )
    }

    private suspend fun getForYou(): List<TodayForYouItem> {
        return try {
            getForYouUseCase.getForYou()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            emptyList()
        }
    }

    private fun toStoryGroups(
        forYou: List<TodayForYouItem>,
        activities: List<FollowingActivity>,
        mode: MediaMode,
    ): ImmutableList<TodayStoryGroup> {
        return TodayStoryGroup.from(
            forYou = forYou.filter { it.media.isInMode(mode) },
            stories = TodayTitleStory.fromActivities(
                activities.filter { it.target.isInMode(mode) },
            ),
        )
    }
}

private fun Target.isInMode(mode: MediaMode): Boolean {
    return isInMode(isMovie = this is Target.MovieTarget, mode = mode)
}

private fun TodayMedia.isInMode(mode: MediaMode): Boolean {
    return isInMode(isMovie = this is TodayMedia.MovieMedia, mode = mode)
}

private fun isInMode(
    isMovie: Boolean,
    mode: MediaMode,
): Boolean {
    return when (mode) {
        MediaMode.Media -> true
        MediaMode.Movies -> isMovie
        MediaMode.Shows -> !isMovie
    }
}
