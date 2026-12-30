package tv.trakt.trakt.core.home.sections.recommended.usecase

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.withIndex
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase
import kotlin.time.Duration.Companion.milliseconds

private val FOLLOW_CHANGE_DELAY = 750.milliseconds

@OptIn(FlowPreview::class)
internal class RecommendedFollowPeopleUseCase(
    private val getFollowedPeopleUseCase: GetFollowedPeopleUseCase,
    private val observeEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
) {
    suspend fun hasFollowCard(filter: GlobalFilter): Boolean {
        return !filter.isActive && observeEnabledUseCase.observeEnabled().first()
    }

    /**
     * Emits when loaded recommendations are out of date: somebody was followed or unfollowed, or the preview
     * was switched.
     */
    fun observeOutdated(): Flow<Unit> {
        return merge(
            observeEnabledUseCase.observeEnabled().drop(1),
            getFollowedPeopleUseCase.observePeople()
                .filterNotNull()
                .map { people -> people.map { it.id }.toSet() }
                .distinctUntilChanged()
                .withIndex()
                .filter { (index, _) -> index > 0 || !getFollowedPeopleUseCase.isLoaded() }
                .debounce(FOLLOW_CHANGE_DELAY),
        ).map {}
    }
}
