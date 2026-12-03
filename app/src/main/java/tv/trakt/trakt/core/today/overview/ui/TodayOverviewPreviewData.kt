package tv.trakt.trakt.core.today.overview.ui

import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.core.today.model.TodayFriendAction
import tv.trakt.trakt.core.today.model.TodayMilestone
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayPersonAction
import tv.trakt.trakt.core.today.overview.model.TodayPersonGroup

internal val PreviewTodayAction = TodayFriendAction(
    key = "1",
    user = PreviewData.user1,
    activityAt = nowUtcInstant(),
    target = FollowingActivity.Target.EpisodeTarget(
        show = PreviewData.show1,
        episode = PreviewData.episode1,
    ),
    detail = FollowingActivity.Detail.Watch,
    episodeCount = 1,
    milestone = TodayMilestone(TodayMilestone.Type.SeasonEnd, season = 1),
    watchRating = 8,
)

internal val PreviewTodayStory = TodayTitleStory(
    media = TodayMedia.ShowMedia(PreviewData.show1),
    actions = persistentListOf(PreviewTodayAction),
    users = persistentListOf(PreviewData.user1),
    averageRating = 8F,
    milestone = PreviewTodayAction.milestone,
    latestAt = nowUtcInstant(),
)

internal val PreviewTodayPersonAction = TodayPersonAction(
    action = PreviewTodayAction,
    media = PreviewTodayStory.media,
)

internal val PreviewTodayPersonGroup = TodayPersonGroup(
    user = PreviewData.user1,
    actions = persistentListOf(PreviewTodayPersonAction),
    latestAt = nowUtcInstant(),
)
