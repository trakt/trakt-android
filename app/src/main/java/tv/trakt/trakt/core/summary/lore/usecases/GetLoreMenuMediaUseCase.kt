package tv.trakt.trakt.core.summary.lore.usecases

import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.core.summary.lore.model.LoreMenuMedia
import tv.trakt.trakt.core.summary.movies.usecases.GetMovieDetailsUseCase
import tv.trakt.trakt.core.summary.shows.usecases.GetShowDetailsUseCase

internal class GetLoreMenuMediaUseCase(
    private val getMovieUseCase: GetMovieDetailsUseCase,
    private val getShowUseCase: GetShowDetailsUseCase,
) {
    suspend fun getMedia(title: LoreTitle): LoreMenuMedia {
        return when (title.type) {
            MediaType.Show -> {
                LoreMenuMedia.Show(
                    getShowUseCase.getLocalShow(title.id) ?: getShowUseCase.getShow(title.id),
                )
            }
            MediaType.Movie, MediaType.Season, MediaType.Episode -> {
                LoreMenuMedia.Movie(
                    getMovieUseCase.getLocalMovie(title.id) ?: getMovieUseCase.getMovie(title.id),
                )
            }
        }
    }
}
