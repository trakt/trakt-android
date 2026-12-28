package tv.trakt.trakt.core.home.sections.recommended.usecase

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.first
import tv.trakt.trakt.common.core.translations.usecase.GetLocalizedTitlesUseCase
import tv.trakt.trakt.common.data.local.AnticipatedRecommendationsLocalSource
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.data.remote.MediaRemoteSource
import tv.trakt.trakt.common.data.remote.MoviesRemoteSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.common.model.recommended.RecommendedSource
import tv.trakt.trakt.common.networking.api.v3.model.V3FollowedPersonCredit
import tv.trakt.trakt.common.networking.api.v3.model.V3MediaRecommendationResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3MovieRecommendationResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendationSource
import tv.trakt.trakt.common.networking.api.v3.model.V3ShowRecommendationResponse
import tv.trakt.trakt.core.discover.DiscoverConfig.DEFAULT_SECTION_LIMIT
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.ObserveFollowPeopleEnabledUseCase

internal class GetAnticipatedRecommendationsUseCase(
    private val moviesRemoteSource: MoviesRemoteSource,
    private val showsRemoteSource: ShowsRemoteSource,
    private val mediaRemoteSource: MediaRemoteSource,
    private val localAnticipatedSource: AnticipatedRecommendationsLocalSource,
    private val localMovieSource: MovieLocalSource,
    private val localShowSource: ShowLocalSource,
    private val getLocalizedTitlesUseCase: GetLocalizedTitlesUseCase,
    private val followPersonUseCase: FollowPersonUseCase,
    private val observeFollowEnabledUseCase: ObserveFollowPeopleEnabledUseCase,
) {
    suspend fun getLocalItems(mode: MediaMode): ImmutableList<RecommendedItem> {
        return localAnticipatedSource.getItems(mode)
            .withAllowedPeople()
            .toImmutableList()
            .also { upsertMedia(it) }
    }

    suspend fun getItems(
        mode: MediaMode,
        limit: Int,
        page: Int = 1,
        skipLocal: Boolean = false,
        filters: GlobalFilter,
    ): ImmutableList<RecommendedItem> {
        followPersonUseCase.awaitSent()

        val items = when (mode) {
            MediaMode.Media -> {
                mediaRemoteSource
                    .getAnticipatedRecommended(limit = limit, page = page, filters = filters)
                    .mapNotNull(::toRecommendedItem)
            }

            MediaMode.Shows -> {
                showsRemoteSource
                    .getAnticipatedRecommended(limit = limit, page = page, filters = filters)
                    .map(::toRecommendedItem)
            }

            MediaMode.Movies -> {
                moviesRemoteSource
                    .getAnticipatedRecommended(limit = limit, page = page, filters = filters)
                    .map(::toRecommendedItem)
            }
        }

        return items
            .withAllowedPeople()
            .localized()
            .toImmutableList()
            .also {
                if (!skipLocal) {
                    localAnticipatedSource.setItems(
                        mode = mode,
                        items = it.take(DEFAULT_SECTION_LIMIT),
                    )
                }
                upsertMedia(it)
            }
    }

    private suspend fun List<RecommendedItem>.withAllowedPeople(): List<RecommendedItem> {
        return when {
            observeFollowEnabledUseCase.observeEnabled().first() -> this
            else -> map { it.withoutPeople() }
        }
    }

    private suspend fun List<RecommendedItem>.localized(): List<RecommendedItem> {
        val titles = getLocalizedTitlesUseCase.getTitles(
            movieIds = filterIsInstance<RecommendedItem.MovieItem>().map { it.movie.ids.trakt },
            showIds = filterIsInstance<RecommendedItem.ShowItem>().map { it.show.ids.trakt },
        )
        return map(titles::recommendedItem)
    }

    private suspend fun upsertMedia(items: List<RecommendedItem>) {
        localShowSource.upsertShows(
            items.filterIsInstance<RecommendedItem.ShowItem>().map { it.show },
        )
        localMovieSource.upsertMovies(
            items.filterIsInstance<RecommendedItem.MovieItem>().map { it.movie },
        )
    }
}

private fun List<V3RecommendationSource>?.toSources(): ImmutableList<RecommendedSource> {
    return orEmpty()
        .map(RecommendedSource::fromDto)
        .toImmutableList()
}

private fun RecommendedItem.withoutPeople(): RecommendedItem {
    return when (this) {
        is RecommendedItem.MovieItem -> copy(followedPeople = persistentListOf())
        is RecommendedItem.ShowItem -> copy(followedPeople = persistentListOf())
    }
}

private fun List<V3FollowedPersonCredit>?.toPeople(): ImmutableList<Person> {
    return orEmpty()
        .map { Person.fromDto(it.person) }
        .toImmutableList()
}

private fun toRecommendedItem(dto: V3MovieRecommendationResponse): RecommendedItem {
    return RecommendedItem.MovieItem(
        movie = Movie.fromDto(dto.movie),
        sources = dto.sources.toSources(),
        followedPeople = dto.followedPeople.toPeople(),
    )
}

private fun toRecommendedItem(dto: V3ShowRecommendationResponse): RecommendedItem {
    return RecommendedItem.ShowItem(
        show = Show.fromDto(dto.show),
        sources = dto.sources.toSources(),
        followedPeople = dto.followedPeople.toPeople(),
    )
}

private fun toRecommendedItem(dto: V3MediaRecommendationResponse): RecommendedItem? {
    val sources = dto.sources.toSources()
    val people = dto.followedPeople.toPeople()
    return dto.show?.let {
        RecommendedItem.ShowItem(show = Show.fromDto(it), sources = sources, followedPeople = people)
    }
        ?: dto.movie?.let {
            RecommendedItem.MovieItem(movie = Movie.fromDto(it), sources = sources, followedPeople = people)
        }
}
