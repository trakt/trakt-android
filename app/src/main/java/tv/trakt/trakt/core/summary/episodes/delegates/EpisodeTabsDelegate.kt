package tv.trakt.trakt.core.summary.episodes.delegates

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
import tv.trakt.trakt.core.summary.episodes.model.AdjacentEpisodes

internal class EpisodeTabsDelegate private constructor(
    private val getSeasonEpisodesUseCase: GetEpisodeSeasonUseCase,
    private val getCreditsUseCase: GetMediaCreditsUseCase,
    private val getStatsUseCase: GetEpisodeStatsUseCase,
    private val scope: CoroutineScope,
    private val showId: TraktId,
) {
    private val infoState = MutableStateFlow(InfoState())
    private val adjacentState = MutableStateFlow(AdjacentEpisodes())

    private var peopleJob: Job? = null
    private var statsJob: Job? = null
    private var adjacentJob: Job? = null
    private var seasonNumbers: List<Int>? = null
    private val seasonsCache = mutableMapOf<Int, List<Episode>>()

    val info: StateFlow<InfoState> = infoState.asStateFlow()
    val adjacentEpisodes: StateFlow<AdjacentEpisodes> = adjacentState.asStateFlow()

    fun load(seasonEpisode: SeasonEpisode) {
        loadPeople(seasonEpisode)
        loadStats(seasonEpisode)
        loadAdjacentEpisodes(seasonEpisode)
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

    private fun loadAdjacentEpisodes(seasonEpisode: SeasonEpisode) {
        adjacentJob?.cancel()
        adjacentState.update { AdjacentEpisodes() }
        adjacentJob = scope.launch {
            try {
                val episodes = getSeasonEpisodes(seasonEpisode.season)
                val index = episodes.indexOfFirst { it.number == seasonEpisode.episode }
                if (index < 0) {
                    adjacentState.update { AdjacentEpisodes() }
                    return@launch
                }

                adjacentState.update {
                    AdjacentEpisodes(
                        previous = episodes.getOrNull(index - 1),
                        next = episodes.getOrNull(index + 1),
                    )
                }

                if (index == 0) {
                    val previous = getAdjacentSeason(seasonEpisode.season, -1)
                        ?.let { getSeasonEpisodes(it).lastOrNull() }
                    adjacentState.update { it.copy(previous = previous) }
                }
                if (index == episodes.lastIndex) {
                    val next = getAdjacentSeason(seasonEpisode.season, 1)
                        ?.let { getSeasonEpisodes(it).firstOrNull() }
                    adjacentState.update { it.copy(next = next) }
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private suspend fun getSeasonEpisodes(season: Int): List<Episode> {
        return seasonsCache[season] ?: getSeasonEpisodesUseCase
            .getSeasonEpisodes(showId = showId, seasonNumber = season)
            .map { it.episode }
            .also { seasonsCache[season] = it }
    }

    private suspend fun getAdjacentSeason(
        season: Int,
        offset: Int,
    ): Int? {
        val numbers = seasonNumbers ?: getSeasonEpisodesUseCase
            .getSeasonNumbers(showId)
            .also { seasonNumbers = it }
        val index = numbers.indexOf(season)
        if (index < 0) {
            return null
        }
        return numbers.getOrNull(index + offset)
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
