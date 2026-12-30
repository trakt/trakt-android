package tv.trakt.trakt.core.home.sections.recommended.usecase

import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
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
import timber.log.Timber
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.MediaMode.Media
import tv.trakt.trakt.common.model.MediaMode.Movies
import tv.trakt.trakt.common.model.MediaMode.Shows
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.people.FollowedPersonTitle
import tv.trakt.trakt.common.model.people.FollowedPersonTitle.MovieTitle
import tv.trakt.trakt.common.model.people.FollowedPersonTitle.ShowTitle
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.common.model.recommended.RecommendedItem.MovieItem
import tv.trakt.trakt.common.model.recommended.RecommendedItem.ShowItem
import tv.trakt.trakt.core.home.sections.recommended.model.FollowedComingSoon
import tv.trakt.trakt.core.people.follow.usecases.GetFollowedPeopleUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase
import kotlin.time.Duration.Companion.milliseconds

private val FOLLOW_CHANGE_DELAY = 750.milliseconds

@OptIn(FlowPreview::class)
internal class GetFollowedComingSoonUseCase(
    private val getFollowedPeopleUseCase: GetFollowedPeopleUseCase,
    private val observeEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val localMovieSource: MovieLocalSource,
    private val localShowSource: ShowLocalSource,
) {
    suspend fun hasFollowCard(filter: GlobalFilter): Boolean {
        return !isLeftOut(filter)
    }

    /**
     * Null when the titles belong in the list but were not loaded yet.
     */
    suspend fun getLocalTitles(filter: GlobalFilter): FollowedComingSoon? {
        return when {
            isLeftOut(filter) -> FollowedComingSoon()
            else -> getFollowedPeopleUseCase.getLocalTitles()?.toComingSoon(filter.mode)
        }
    }

    /**
     * Never fails: without these titles the recommendations still show.
     */
    suspend fun getTitles(filter: GlobalFilter): FollowedComingSoon {
        if (isLeftOut(filter)) {
            return FollowedComingSoon()
        }

        return try {
            getFollowedPeopleUseCase.getTitles().toComingSoon(filter.mode)
        } catch (error: Exception) {
            error.rethrowCancellation()
            Timber.recordError(error)
            FollowedComingSoon(hasFollowCard = true)
        }
    }

    /**
     * Emits when loaded titles are out of date: somebody was followed or unfollowed, or the preview was switched.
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

    private suspend fun isLeftOut(filter: GlobalFilter): Boolean {
        return filter.isActive || !observeEnabledUseCase.observeEnabled().first()
    }

    private suspend fun List<FollowedPersonTitle>.toComingSoon(mode: MediaMode): FollowedComingSoon {
        val titles = filter {
            when (mode) {
                Media -> true
                Movies -> it is MovieTitle
                Shows -> it is ShowTitle
            }
        }
        val items = titles.map(::toRecommendedItem)
        val movies = items.filterIsInstance<MovieItem>().map { it.movie }
        val shows = items.filterIsInstance<ShowItem>().map { it.show }

        localMovieSource.upsertMovies(movies)
        localShowSource.upsertShows(shows)

        val localized = getLocalizedTitlesUseCase.getTitles(
            movieIds = movies.map { it.ids.trakt },
            showIds = shows.map { it.ids.trakt },
        )

        return FollowedComingSoon(
            items = items.map(localized::recommendedItem).toImmutableList(),
            people = items.zip(titles)
                .associate { (item, title) -> item.key to title.people }
                .toImmutableMap(),
            hasFollowCard = true,
        )
    }
}

private fun toRecommendedItem(title: FollowedPersonTitle): RecommendedItem {
    return when (title) {
        is MovieTitle -> MovieItem(movie = title.movie)
        is ShowTitle -> ShowItem(show = title.show)
    }
}
