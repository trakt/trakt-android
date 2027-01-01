package tv.trakt.trakt.core.checkin.data.wear

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.core.favorites.usecases.UpdateMovieFavoritesUseCase
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.reactions.MediaReaction
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.checkin.model.CheckInState
import tv.trakt.trakt.core.checkin.model.reactionsTarget
import tv.trakt.trakt.core.offline.model.OfflineQueuedException
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase
import tv.trakt.trakt.core.reactions.media.usecases.DeleteMediaReactionUseCase
import tv.trakt.trakt.core.reactions.media.usecases.LoadUserMediaReactionsUseCase
import tv.trakt.trakt.core.reactions.media.usecases.PostMediaReactionUseCase

private const val SOURCE = "wear"

/**
 * Applies what the user did on the watch to the title of the active check-in.
 */
internal class WearCheckInActions(
    private val checkInManager: CheckInManager,
    private val scheduleRatingUseCase: ScheduleRatingUseCase,
    private val updateMovieFavoritesUseCase: UpdateMovieFavoritesUseCase,
    private val loadUserReactionsUseCase: LoadUserMediaReactionsUseCase,
    private val postReactionUseCase: PostMediaReactionUseCase,
    private val deleteReactionUseCase: DeleteMediaReactionUseCase,
    private val analytics: Analytics,
) {
    // Every message starts its own coroutine, and two writes to one title must not interleave.
    private val writeMutex = Mutex()

    /** Returns whether the rating was accepted. */
    suspend fun rate(rating: Int): Boolean {
        // A rating of 0 removes the rating.
        if (rating !in 0..WearCheckIn.RATING_MAX) {
            Timber.w("Invalid rating from the watch: %s", rating)
            return false
        }

        return when (val state = checkInManager.restoreActive()) {
            is CheckInState.ActiveMovie -> {
                scheduleRatingUseCase.schedule(
                    mediaId = state.movie.ids.trakt,
                    mediaType = MediaType.Movie,
                    rating = rating,
                    source = SOURCE,
                )
                true
            }
            is CheckInState.ActiveEpisode -> {
                scheduleRatingUseCase.schedule(
                    mediaId = state.episode.ids.trakt,
                    mediaType = MediaType.Episode,
                    rating = rating,
                    source = SOURCE,
                )
                true
            }
            CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
                Timber.d("No active check-in to rate")
                false
            }
        }
    }

    /** Returns whether the change was saved, or queued until the phone is online. */
    suspend fun setFavorite(favorite: Boolean): Boolean {
        val movie = (checkInManager.restoreActive() as? CheckInState.ActiveMovie)?.movie
        if (movie == null) {
            Timber.d("No active movie check-in to favorite")
            return false
        }

        return writeMutex.withLock {
            try {
                if (favorite) {
                    updateMovieFavoritesUseCase.addToFavorites(movie)
                    analytics.ratings.logFavoriteAdd(mediaType = MediaType.Movie.value)
                } else {
                    updateMovieFavoritesUseCase.removeFromFavorites(movie.ids.trakt)
                    analytics.ratings.logFavoriteRemove(
                        mediaType = MediaType.Movie.value,
                        source = SOURCE,
                    )
                }
                true
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (error !is OfflineQueuedException) {
                        Timber.recordError(error)
                    }
                }
                error is OfflineQueuedException
            }
        }
    }

    /** Returns the reactions held after the change, or null when it could not be applied. */
    suspend fun setReactions(values: List<String>): List<String>? {
        val target = checkInManager.restoreActive().reactionsTarget
        if (target == null) {
            Timber.d("No check-in that takes reactions")
            return null
        }

        val picked = values
            .mapNotNull(MediaReaction::fromValue)
            .distinct()
            .take(MediaReaction.MAX_PER_MEDIA)
            .toSet()

        return writeMutex.withLock {
            try {
                val held = when {
                    loadUserReactionsUseCase.isLoaded(target) -> loadUserReactionsUseCase.loadLocalReactions(target)
                    else -> loadUserReactionsUseCase.loadReactions(target)
                }.map { it.reaction }.toSet()

                // Removals go first, so a swap never trips the per-item cap.
                val removed = held - picked
                if (removed.isNotEmpty()) {
                    deleteReactionUseCase.deleteReactions(target, removed)
                    removed.forEach {
                        analytics.reactions.logMediaReactionRemove(
                            reaction = it.value,
                            mediaType = target.type.value,
                            source = SOURCE,
                        )
                    }
                }

                val added = picked - held
                if (added.isNotEmpty()) {
                    postReactionUseCase.postReactions(target, added.toList())
                    added.forEach {
                        analytics.reactions.logMediaReactionAdd(
                            reaction = it.value,
                            mediaType = target.type.value,
                            source = SOURCE,
                        )
                    }
                }

                loadUserReactionsUseCase.loadLocalReactions(target)
                    .map { it.reaction.value }
                    .distinct()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
                null
            }
        }
    }
}
