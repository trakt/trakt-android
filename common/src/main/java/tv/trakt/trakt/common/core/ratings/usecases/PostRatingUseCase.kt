package tv.trakt.trakt.common.core.ratings.usecases

import tv.trakt.trakt.common.data.remote.RatingsRemoteSource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.MediaType.Episode
import tv.trakt.trakt.common.model.MediaType.Movie
import tv.trakt.trakt.common.model.MediaType.Season
import tv.trakt.trakt.common.model.MediaType.Show
import tv.trakt.trakt.common.model.TraktId

class PostRatingUseCase(
    private val remoteSource: RatingsRemoteSource,
) {
    suspend fun postRating(
        mediaId: TraktId,
        mediaType: MediaType,
        rating: Int,
    ) {
        when (mediaType) {
            Movie -> {
                remoteSource.postMovieRating(
                    id = mediaId,
                    rating = rating,
                )
            }

            Show -> {
                remoteSource.postShowRating(
                    id = mediaId,
                    rating = rating,
                )
            }

            Episode -> {
                remoteSource.postEpisodeRating(
                    id = mediaId,
                    rating = rating,
                )
            }

            Season -> {
                remoteSource.postSeasonRating(
                    id = mediaId,
                    rating = rating,
                )
            }
        }
    }
}
