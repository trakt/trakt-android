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
import tv.trakt.trakt.core.summary.episodes.EpisodeDetailsState.InfoState
import tv.trakt.trakt.core.summary.episodes.features.info.usecase.GetEpisodeStatsUseCase
import tv.trakt.trakt.core.summary.episodes.features.season.usecases.GetEpisodeSeasonUseCase

internal class EpisodeTabsDelegate private constructor(
    private val getSeasonEpisodesUseCase: GetEpisodeSeasonUseCase,
    private val getCreditsUseCase: GetMediaCreditsUseCase,
    private val getStatsUseCase: GetEpisodeStatsUseCase,
    private val scope: CoroutineScope,
    private val showId: TraktId,
) {
    private val infoState = MutableStateFlow(InfoState())
    private val seasonEpisodesState = MutableStateFlow<ImmutableList<Episode>>(EmptyImmutableList)

    private var peopleJob: Job? = null
    private var statsJob: Job? = null
    private var seasonEpisodesJob: Job? = null

    val info: StateFlow<InfoState> = infoState.asStateFlow()
    val seasonEpisodes: StateFlow<ImmutableList<Episode>> = seasonEpisodesState.asStateFlow()

    fun load(seasonEpisode: SeasonEpisode) {
        loadPeople(seasonEpisode)
        loadStats(seasonEpisode)
        loadSeasonEpisodes(seasonEpisode.season)
    }

    private fun loadPeople(seasonEpisode: SeasonEpisode) {
        peopleJob?.cancel()
        peopleJob = scope.launch {
            try {
                infoState.update {
                    it.copy(
                        cast = EmptyImmutableList,
                        supporting = EmptyImmutableList,
                        crew = EmptyImmutableList,
                        peopleLoading = true,
                    )
                }
                val credits = getCreditsUseCase.getCredits(
                    CreditsSource.Episode(
                        showId = showId,
                        season = seasonEpisode.season,
                        episode = seasonEpisode.episode,
                    ),
                )
                infoState.update {
                    it.copy(
                        cast = credits.main,
                        supporting = credits.supporting,
                        crew = credits.crew,
                        peopleLoading = false,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    infoState.update { it.copy(peopleLoading = false) }
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadStats(seasonEpisode: SeasonEpisode) {
        statsJob?.cancel()
        statsJob = scope.launch {
            try {
                infoState.update { it.copy(stats = null, statsLoading = true) }
                val stats = getStatsUseCase.getStats(
                    showId = showId,
                    season = seasonEpisode.season,
                    episode = seasonEpisode.episode,
                )
                infoState.update { it.copy(stats = stats, statsLoading = false) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    infoState.update { it.copy(statsLoading = false) }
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
        private val getStatsUseCase: GetEpisodeStatsUseCase,
    ) {
        fun create(
            scope: CoroutineScope,
            showId: TraktId,
        ): EpisodeTabsDelegate {
            return EpisodeTabsDelegate(
                getSeasonEpisodesUseCase = getSeasonEpisodesUseCase,
                getCreditsUseCase = getCreditsUseCase,
                getStatsUseCase = getStatsUseCase,
                scope = scope,
                showId = showId,
            )
        }
    }
}
