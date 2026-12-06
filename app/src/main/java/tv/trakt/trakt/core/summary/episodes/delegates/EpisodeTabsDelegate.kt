package tv.trakt.trakt.core.summary.episodes.delegates

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.SeasonEpisode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.summary.credits.model.CreditsSource
import tv.trakt.trakt.core.summary.credits.usecases.GetMediaCreditsUseCase
import tv.trakt.trakt.core.summary.episodes.EpisodeDetailsState.PeopleState
import tv.trakt.trakt.core.summary.episodes.features.season.usecases.GetEpisodeSeasonUseCase

internal class EpisodeTabsDelegate private constructor(
    private val getSeasonEpisodesUseCase: GetEpisodeSeasonUseCase,
    private val getCreditsUseCase: GetMediaCreditsUseCase,
    private val scope: CoroutineScope,
    private val showId: TraktId,
) {
    private val peopleState = MutableStateFlow(PeopleState())
    private val seasonEpisodesState = MutableStateFlow<ImmutableList<Episode>>(EmptyImmutableList)

    private var peopleJob: Job? = null
    private var seasonEpisodesJob: Job? = null

    val people: StateFlow<PeopleState> = peopleState.asStateFlow()
    val seasonEpisodes: StateFlow<ImmutableList<Episode>> = seasonEpisodesState.asStateFlow()

    fun load(seasonEpisode: SeasonEpisode) {
        loadPeople(seasonEpisode)
        loadSeasonEpisodes(seasonEpisode.season)
    }

    private fun loadPeople(seasonEpisode: SeasonEpisode) {
        peopleJob?.cancel()
        peopleJob = scope.launch {
            try {
                peopleState.update { PeopleState(loading = true) }
                val credits = getCreditsUseCase.getCredits(
                    CreditsSource.Episode(
                        showId = showId,
                        season = seasonEpisode.season,
                        episode = seasonEpisode.episode,
                    ),
                )
                peopleState.update {
                    PeopleState(
                        cast = (credits.main + credits.supporting).toImmutableList(),
                        crew = credits.crew,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    peopleState.update { PeopleState() }
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadSeasonEpisodes(season: Int) {
        if (seasonEpisodesState.value.firstOrNull()?.season == season) {
            return
        }
        seasonEpisodesJob?.cancel()
        seasonEpisodesJob = scope.launch {
            try {
                seasonEpisodesState.update { EmptyImmutableList }
                val episodes = getSeasonEpisodesUseCase.getSeasonEpisodes(
                    showId = showId,
                    seasonNumber = season,
                )
                seasonEpisodesState.update {
                    episodes.map { item -> item.episode }.toImmutableList()
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    class Factory(
        private val getSeasonEpisodesUseCase: GetEpisodeSeasonUseCase,
        private val getCreditsUseCase: GetMediaCreditsUseCase,
    ) {
        fun create(
            scope: CoroutineScope,
            showId: TraktId,
        ): EpisodeTabsDelegate {
            return EpisodeTabsDelegate(
                getSeasonEpisodesUseCase = getSeasonEpisodesUseCase,
                getCreditsUseCase = getCreditsUseCase,
                scope = scope,
                showId = showId,
            )
        }
    }
}
