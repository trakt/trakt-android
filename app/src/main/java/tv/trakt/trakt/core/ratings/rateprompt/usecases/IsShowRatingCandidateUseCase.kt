package tv.trakt.trakt.core.ratings.rateprompt.usecases

import tv.trakt.trakt.common.model.EpisodeType
import tv.trakt.trakt.common.model.EpisodeType.MidSeasonFinale
import tv.trakt.trakt.common.model.EpisodeType.SeasonFinale
import tv.trakt.trakt.common.model.EpisodeType.SeriesFinale

internal const val SHOW_BINGE_EPISODE_THRESHOLD = 3

/**
 * Decides whether a watched episode is a good moment to ask the user to rate its show.
 *
 * Deliberately does not reuse [EpisodeType.isFinale]: that property drives the calendar and
 * up-next tags and excludes [MidSeasonFinale], which still counts as a rating moment here.
 */
internal class IsShowRatingCandidateUseCase {
    private companion object {
        val finaleTypes = setOf(SeriesFinale, SeasonFinale, MidSeasonFinale)
    }

    fun isCandidate(
        episodeType: EpisodeType?,
        showPlaysInBingeWindow: Int,
    ): Boolean {
        val isFinale = episodeType in finaleTypes
        val isBinge = showPlaysInBingeWindow >= SHOW_BINGE_EPISODE_THRESHOLD

        return isFinale || isBinge
    }
}
