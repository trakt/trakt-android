package tv.trakt.trakt.core.today.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.FollowingActivity.Detail
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.model.User
import java.time.Instant

/** All friend actions on a single title within the Today window. */
@Immutable
internal data class TodayTitleStory(
    val media: TodayMedia,
    val actions: ImmutableList<TodayFriendAction>,
    val users: ImmutableList<User>,
    val averageRating: Float?,
    val milestone: TodayMilestone?,
    val latestAt: Instant,
) {
    val key: String
        get() = media.key

    val isAverageRating: Boolean
        get() = titleRatings(actions).size > 1

    companion object {
        /** Groups activities by title, newest title first. */
        fun fromActivities(activities: List<FollowingActivity>): List<TodayTitleStory> {
            return activities
                .distinctBy { it.key }
                .groupBy { it.target.media.key }
                .values
                .map { group ->
                    fromActions(
                        media = group.first().target.media,
                        actions = group.map(TodayFriendAction::fromActivity),
                    )
                }
                .sortedByDescending { it.latestAt }
        }

        private fun fromActions(
            media: TodayMedia,
            actions: List<TodayFriendAction>,
        ): TodayTitleStory {
            val merged = mergeRatings(mergeEpisodeWatches(actions))

            return TodayTitleStory(
                media = media,
                actions = merged.toImmutableList(),
                users = merged
                    .map { it.user }
                    .distinctBy { it.ids.trakt }
                    .toImmutableList(),
                averageRating = averageRating(merged),
                milestone = TodayMilestone.strongest(merged.map { it.milestone }),
                latestAt = merged.firstOrNull()?.activityAt ?: Instant.EPOCH,
            )
        }

        /**
         * Collapses each friend's episode watches into their most recent one, so a binge
         * reads as one action instead of one per episode.
         */
        private fun mergeEpisodeWatches(actions: List<TodayFriendAction>): List<TodayFriendAction> {
            return actions
                .sortedByDescending { it.activityAt }
                .fold(LinkedHashMap<String, TodayFriendAction>()) { result, action ->
                    if (!action.isEpisodeWatch) {
                        result[action.key] = action
                        return@fold result
                    }

                    val key = "watch-${action.user.ids.trakt.value}"
                    val latest = result[key]
                    result[key] = latest?.copy(
                        episodeCount = latest.episodeCount + action.episodeCount,
                        milestone = TodayMilestone.strongest(listOf(latest.milestone, action.milestone)),
                    ) ?: action
                    result
                }
                .values
                .sortedByDescending { it.activityAt }
        }

        /**
         * Folds each friend rating into their single watch of the same movie or episode, so
         * watching and rating reads as one action. Binges keep their ratings apart.
         */
        private fun mergeRatings(actions: List<TodayFriendAction>): List<TodayFriendAction> {
            val ratedWatches = actions
                .filter { it.detail is Detail.Rating }
                .mapNotNull { rating ->
                    actions
                        .firstOrNull { isRatingOfWatch(it, rating) }
                        ?.let { watch -> watch.key to rating }
                }
                .distinctBy { (watchKey, _) -> watchKey }
                .toMap()

            val foldedRatings = ratedWatches.values.map { it.key }.toSet()

            return actions
                .filterNot { it.key in foldedRatings }
                .map { action ->
                    ratedWatches[action.key]
                        ?.let { action.copy(watchRating = it.rating) }
                        ?: action
                }
        }

        private fun isRatingOfWatch(
            watch: TodayFriendAction,
            rating: TodayFriendAction,
        ): Boolean {
            if (watch.detail !is Detail.Watch) return false
            if (watch.user.ids.trakt != rating.user.ids.trakt) return false
            if (watch.target::class != rating.target::class) return false
            if (watch.episodeCount > 1) return false

            return watch.episode?.ids?.trakt == rating.episode?.ids?.trakt
        }

        private fun averageRating(actions: List<TodayFriendAction>): Float? {
            val ratings = titleRatings(actions)

            if (ratings.isEmpty()) return null
            return ratings.average().toFloat()
        }

        private fun titleRatings(actions: List<TodayFriendAction>): List<Int> {
            return actions
                .filter { it.isTitleRating }
                .distinctBy { it.user.ids.trakt }
                .mapNotNull { it.rating }
        }
    }
}
