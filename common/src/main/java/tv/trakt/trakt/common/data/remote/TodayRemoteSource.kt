package tv.trakt.trakt.common.data.remote

import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.networking.api.v3.V3SocialApi
import java.time.Instant

private const val PAGE_LIMIT = 250

// Caps a runaway feed; a day of activity from followed users fits well within it.
private const val MAX_PAGES = 4

class TodayRemoteSource(
    private val v3SocialApi: V3SocialApi,
) {
    /** All activity of followed users within [window], or the API's rolling Today window when null. */
    suspend fun getFollowingActivities(window: ClosedRange<Instant>? = null): List<FollowingActivity> {
        val entries = buildList {
            for (page in 1..MAX_PAGES) {
                val items = v3SocialApi.getFollowingActivities(
                    pagination = Pagination(page = page, limit = PAGE_LIMIT),
                    window = window,
                )
                addAll(items)
                if (items.size < PAGE_LIMIT) break
            }
        }

        return entries.mapNotNull(FollowingActivity::fromDto)
    }

    suspend fun getFollowingActivitiesCount(window: ClosedRange<Instant>? = null): Int {
        return v3SocialApi.getFollowingActivitiesCount(window)
    }
}
