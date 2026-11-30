package tv.trakt.trakt.core.today.overview.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.today.model.FollowingActivity
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.core.today.model.TodayStoryGroup
import tv.trakt.trakt.core.today.model.TodayTitleStory
import java.time.ZoneId

private const val MAX_MOST_ACTIVE = 5

@Immutable
internal data class TodayOverview(
    val titles: ImmutableList<TodayTitleStory> = EmptyImmutableList,
    val forYou: ImmutableList<TodayForYouItem> = EmptyImmutableList,
    val firstStoryKey: String? = null,
    val hero: TodayTitleStory? = null,
    val actionCount: Int = 0,
    val feedSections: ImmutableList<TodayFeedSection> = EmptyImmutableList,
    val personGroups: ImmutableList<TodayPersonGroup> = EmptyImmutableList,
    val mostActive: ImmutableList<TodayPersonGroup> = EmptyImmutableList,
) {
    val isEmpty: Boolean
        get() = titles.isEmpty() && forYou.isEmpty()

    companion object {
        fun from(
            activities: List<FollowingActivity>,
            forYou: List<TodayForYouItem>,
            zone: ZoneId,
        ): TodayOverview {
            val titles = TodayTitleStory.fromActivities(activities)
            val hero = pickHero(titles)
            val actions = toPersonActions(titles)
            val personGroups = toPersonGroups(actions)

            return TodayOverview(
                titles = titles.toImmutableList(),
                forYou = forYou.toImmutableList(),
                firstStoryKey = TodayStoryGroup.from(forYou, titles).firstOrNull()?.key,
                hero = hero,
                actionCount = actions.size,
                feedSections = toFeedSections(
                    actions = actions.filter { it.media.key != hero?.key },
                    zone = zone,
                ),
                personGroups = personGroups,
                mostActive = personGroups
                    .sortedByDescending { it.actions.size }
                    .take(MAX_MOST_ACTIVE)
                    .toImmutableList(),
            )
        }

        /** A milestone leads, otherwise the title most followed users were on. */
        private fun pickHero(titles: List<TodayTitleStory>): TodayTitleStory? {
            return titles.firstOrNull { it.milestone != null }
                ?: titles.sortedByDescending { it.users.size }.firstOrNull()
        }

        private fun toPersonActions(titles: List<TodayTitleStory>): List<TodayPersonAction> {
            return titles
                .flatMap { story ->
                    story.actions.map { TodayPersonAction(action = it, media = story.media) }
                }
                .sortedByDescending { it.action.activityAt }
        }

        private fun toPersonGroups(actions: List<TodayPersonAction>): ImmutableList<TodayPersonGroup> {
            return actions
                .groupBy { it.action.user.ids.trakt }
                .values
                .map { userActions ->
                    TodayPersonGroup(
                        user = userActions.first().action.user,
                        actions = userActions.toImmutableList(),
                        latestAt = userActions.first().action.activityAt,
                    )
                }
                .sortedByDescending { it.latestAt }
                .toImmutableList()
        }

        private fun toFeedSections(
            actions: List<TodayPersonAction>,
            zone: ZoneId,
        ): ImmutableList<TodayFeedSection> {
            return actions
                .groupBy { action ->
                    val local = action.action.activityAt.atZone(zone)
                    local.toLocalDate() to TodayDayPart.of(local.toLocalTime())
                }
                .map { (key, entries) ->
                    val (day, part) = key
                    TodayFeedSection(
                        key = "$day-${part.name}",
                        part = part,
                        day = day,
                        entries = entries.toImmutableList(),
                    )
                }
                .toImmutableList()
        }
    }
}
