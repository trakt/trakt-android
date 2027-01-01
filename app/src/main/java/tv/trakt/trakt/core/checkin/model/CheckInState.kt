package tv.trakt.trakt.core.checkin.model

import tv.trakt.trakt.common.helpers.coil.withFallback
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Images.Size
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.reactions.MediaReactionsTarget
import tv.trakt.trakt.core.checkin.model.CheckInState.ActiveEpisode
import tv.trakt.trakt.core.checkin.model.CheckInState.ActiveMovie
import java.time.Instant

sealed interface CheckInState {
    object Idle : CheckInState

    object Loading : CheckInState

    data class Error(
        val error: Exception,
    ) : CheckInState

    data class ActiveMovie(
        val movie: Movie,
        val startedAt: Instant,
        val expiresAt: Instant,
        val endsAt: Instant,
    ) : CheckInState

    data class ActiveEpisode(
        val show: Show,
        val episode: Episode,
        val startedAt: Instant,
        val expiresAt: Instant,
        val endsAt: Instant,
    ) : CheckInState

    fun isActive(): Boolean {
        return when (this) {
            is Idle, is Loading, is Error -> false
            is ActiveMovie, is ActiveEpisode -> true
        }
    }

    fun isIdleOrActive(): Boolean {
        return when (this) {
            is Idle, is ActiveMovie, is ActiveEpisode -> true
            is Loading, is Error -> false
        }
    }
}

val CheckInState.id: Int?
    get() {
        return when (this) {
            is ActiveMovie -> movie.ids.trakt.value
            is ActiveEpisode -> episode.ids.trakt.value
            else -> null
        }
    }

val CheckInState.type: MediaType?
    get() {
        return when (this) {
            is ActiveMovie -> MediaType.Movie
            is ActiveEpisode -> MediaType.Episode
            else -> null
        }
    }

val CheckInState.reactionsTarget: MediaReactionsTarget?
    get() {
        return when (this) {
            is ActiveMovie -> MediaReactionsTarget(MediaType.Movie, movie.ids.trakt)
            else -> null
        }
    }

val CheckInState.title: String?
    get() {
        return when (this) {
            is ActiveMovie -> movie.title
            is ActiveEpisode -> show.title
            else -> null
        }
    }

val CheckInState.image: String?
    get() {
        return when (this) {
            is ActiveMovie -> {
                movie.images?.getFanartUrl(Size.Thumb)
            }
            is ActiveEpisode -> {
                show.images?.getFanartUrl(Size.Thumb)
                    .withFallback(episode.images?.getScreenshotUrl(Size.Thumb))
            }
            else -> {
                null
            }
        }
    }

val CheckInState.startedAt: Instant?
    get() {
        return when (this) {
            is ActiveMovie -> this.startedAt
            is ActiveEpisode -> this.startedAt
            else -> null
        }
    }

val CheckInState.expiresAt: Instant?
    get() {
        return when (this) {
            is ActiveMovie -> this.expiresAt
            is ActiveEpisode -> this.expiresAt
            else -> null
        }
    }

val CheckInState.endsAt: Instant?
    get() {
        return when (this) {
            is ActiveMovie -> this.endsAt
            is ActiveEpisode -> this.endsAt
            else -> null
        }
    }

val CheckInState.afterCredits: Int
    get() {
        return when (this) {
            is ActiveMovie -> movie.postCredits.size
            else -> 0
        }
    }
