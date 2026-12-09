package tv.trakt.trakt.core.trivia.usecases

import androidx.appcompat.app.AppCompatDelegate
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.trivia.Trivia
import tv.trakt.trakt.common.model.trivia.TriviaFact
import tv.trakt.trakt.common.networking.api.v3.V3MediaInsightsApi
import java.util.Locale

private const val SUMMARY_LIMIT = 3

internal class GetTriviaUseCase(
    private val v3MediaInsightsApi: V3MediaInsightsApi,
) {
    suspend fun getTrivia(
        mediaId: TraktId,
        mediaType: MediaType,
    ): Trivia {
        val locale = AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.US
        val response = when (mediaType) {
            MediaType.Movie -> {
                v3MediaInsightsApi.getMovieTrivia(
                    movieId = mediaId,
                    locale = locale,
                )
            }

            MediaType.Show -> {
                v3MediaInsightsApi.getShowTrivia(
                    showId = mediaId,
                    locale = locale,
                )
            }

            MediaType.Season, MediaType.Episode -> {
                error("Trivia is not available for $mediaType")
            }
        }

        val summary = response.summary.orEmpty()
        val items = response.items.orEmpty()

        return Trivia(
            summary = summary
                .take(SUMMARY_LIMIT)
                .toImmutableList(),
            facts = items
                .map {
                    TriviaFact(
                        id = it.id,
                        category = it.category,
                        text = it.text,
                        order = it.order,
                        spoiler = it.spoiler,
                    )
                }
                .sortedBy { it.order }
                .toImmutableList(),
        )
    }
}
