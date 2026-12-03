
package tv.trakt.trakt.app.core.details.episode.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.app.core.details.ratings.UserRatingState
import tv.trakt.trakt.app.core.details.ratings.usecases.ChangeRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.GetUserRatingUseCase
import tv.trakt.trakt.app.core.details.ratings.usecases.IsWatchedUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.helpers.StaticStringResource
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId

internal class EpisodeUserRatingDelegate private constructor(
    private val sessionManager: SessionManager,
    private val getUserRatingUseCase: GetUserRatingUseCase,
    private val changeRatingUseCase: ChangeRatingUseCase,
    private val isWatchedUseCase: IsWatchedUseCase,
    private val scope: CoroutineScope,
    private val showId: TraktId,
    private val episodeId: TraktId,
    private val onMessage: (StringResource) -> Unit,
    private val currentEpisode: () -> Episode?,
) {
    private val userRatingState = MutableStateFlow(UserRatingState())

    private var userDataLoaded = false

    val userRating = userRatingState.asStateFlow()

    fun load() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                coroutineScope {
                    val ratingAsync = async { getUserRatingUseCase.getRating(episodeId, MediaType.Episode) }
                    val watchedAsync = async { isWatchedUseCase.isEpisodeWatched(showId, episodeId) }
                    val rating = ratingAsync.await()
                    val watched = watchedAsync.await()
                    userRatingState.update { it.copy(rating = rating, watched = watched) }
                }
                userDataLoaded = true
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading user rating data")
                }
            }
        }
    }

    fun loadWatched() {
        scope.launch {
            if (!userDataLoaded || !sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val watched = isWatchedUseCase.isEpisodeWatched(
                    showId = showId,
                    episodeId = episodeId,
                )
                userRatingState.update { it.copy(watched = watched) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.e(error, "Error loading watched status")
                }
            }
        }
    }

    fun changeRating(rating: Int?) {
        scope.launch {
            val episodeId = currentEpisode()?.ids?.trakt ?: return@launch
            if (!sessionManager.isAuthenticated() || userRatingState.value.loading) {
                return@launch
            }
            val previousRating = userRatingState.value.rating
            try {
                userRatingState.update { it.copy(rating = rating, loading = true) }
                changeRatingUseCase.changeRating(
                    mediaId = episodeId,
                    mediaType = MediaType.Episode,
                    rating = rating,
                )
                userRatingState.update { it.copy(loading = false) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    userRatingState.update { it.copy(rating = previousRating, loading = false) }
                    onMessage(StaticStringResource(error.toString()))
                    Timber.e(error, "Error changing rating")
                }
            }
        }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val getUserRatingUseCase: GetUserRatingUseCase,
        private val changeRatingUseCase: ChangeRatingUseCase,
        private val isWatchedUseCase: IsWatchedUseCase,
    ) {
        fun create(
            scope: CoroutineScope,
            showId: TraktId,
            episodeId: TraktId,
            onMessage: (StringResource) -> Unit,
            currentEpisode: () -> Episode?,
        ): EpisodeUserRatingDelegate {
            return EpisodeUserRatingDelegate(
                sessionManager = sessionManager,
                getUserRatingUseCase = getUserRatingUseCase,
                changeRatingUseCase = changeRatingUseCase,
                isWatchedUseCase = isWatchedUseCase,
                scope = scope,
                showId = showId,
                episodeId = episodeId,
                onMessage = onMessage,
                currentEpisode = currentEpisode,
            )
        }
    }
}
