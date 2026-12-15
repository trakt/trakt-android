package tv.trakt.trakt.core.summary.episodes.delegates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.MediaType.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase
import tv.trakt.trakt.core.summary.episodes.EpisodeDetailsState.UserRatingsState
import tv.trakt.trakt.core.summary.ui.RATE_NOW_SOURCE

internal class EpisodeUserRatingDelegate private constructor(
    private val scheduleRatingUseCase: ScheduleRatingUseCase,
    private val loadRatingUseCase: LoadUserRatingsUseCase,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope,
    private val episodeId: () -> TraktId,
    private val origin: ChangeOrigin,
) {
    private val userRatingState = MutableStateFlow<UserRatingsState?>(null)

    private var loadJob: Job? = null
    private val ratingJobs = mutableMapOf<TraktId, Job>()

    val userRating = userRatingState.asStateFlow()

    fun load() {
        loadJob?.cancel()
        userRatingState.update { null }
        loadJob = scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                userRatingState.update {
                    UserRatingsState(
                        loading = Loading,
                    )
                }

                if (!loadRatingUseCase.isEpisodesLoaded()) {
                    loadRatingUseCase.loadEpisodes()
                }

                val userRatings = loadRatingUseCase.loadLocalEpisodes()
                val userRating = userRatings[episodeId()]

                userRatingState.update {
                    UserRatingsState(
                        rating = userRating,
                        loading = Done,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun refresh() {
        scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                val userRating = loadRatingUseCase.loadLocalEpisodes()[episodeId()]
                userRatingState.update { state ->
                    state?.copy(rating = userRating)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun addRating(newRating: Int) {
        val mediaId = episodeId()
        ratingJobs[mediaId]?.cancel()
        ratingJobs[mediaId] = scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            val isCurrent = episodeId() == mediaId
            if (isCurrent && userRatingState.value?.rating?.rating == newRating) {
                Timber.d("Rating is already %s, skipping update", newRating)
                return@launch
            }

            if (isCurrent) {
                userRatingState.update {
                    UserRatingsState(
                        rating = UserRating(
                            mediaId = mediaId,
                            mediaType = Episode,
                            rating = newRating,
                        ),
                        loading = Done,
                    )
                }
            }

            scheduleRatingUseCase.schedule(
                mediaId = mediaId,
                mediaType = Episode,
                rating = newRating,
                origin = origin,
                source = RATE_NOW_SOURCE,
            )
        }
    }

    fun removeRating() {
        val mediaId = episodeId()
        ratingJobs[mediaId]?.cancel()
        ratingJobs[mediaId] = scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }

            val isCurrent = episodeId() == mediaId
            if (isCurrent && userRatingState.value?.rating?.rating == 0) {
                Timber.d("Rating is already 0, skipping removal")
                return@launch
            }

            if (isCurrent) {
                userRatingState.update {
                    UserRatingsState(
                        rating = UserRating(
                            mediaId = mediaId,
                            mediaType = Episode,
                            rating = 0,
                            favorite = it?.rating?.favorite == true,
                        ),
                        loading = Done,
                    )
                }
            }

            scheduleRatingUseCase.schedule(
                mediaId = mediaId,
                mediaType = Episode,
                rating = 0, // A rating of 0 indicates removal of rating
                origin = origin,
                source = RATE_NOW_SOURCE,
            )
        }
    }

    class Factory(
        private val scheduleRatingUseCase: ScheduleRatingUseCase,
        private val loadRatingUseCase: LoadUserRatingsUseCase,
        private val sessionManager: SessionManager,
    ) {
        fun create(
            scope: CoroutineScope,
            episodeId: () -> TraktId,
            origin: ChangeOrigin,
        ): EpisodeUserRatingDelegate {
            return EpisodeUserRatingDelegate(
                scheduleRatingUseCase = scheduleRatingUseCase,
                loadRatingUseCase = loadRatingUseCase,
                sessionManager = sessionManager,
                scope = scope,
                episodeId = episodeId,
                origin = origin,
            )
        }
    }
}
