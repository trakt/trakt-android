package tv.trakt.trakt.core.summary.shows

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity

@Immutable
internal data class ShowDetailsState(
    val show: Show? = null,
    val showRatings: ExternalRating? = null,
    val showUserRating: UserRatingsState? = null,
    val showProgress: ProgressState? = null,
    val showCreators: ImmutableList<Person>? = null,
    val showTranslation: MediaTranslation? = null,
    val showSocials: ImmutableList<MediaSocialActivity>? = null,
    val navigateEpisode: Pair<TraktId, Episode>? = null,
    val loading: LoadingState = LoadingState.Idle,
    val loadingProgress: LoadingState = LoadingState.Idle,
    val loadingLists: LoadingState = LoadingState.Idle,
    val loadingFavorite: LoadingState = LoadingState.Idle,
    val info: StringResource? = null,
    val notePrompt: Boolean = false,
    val watchlistPrompt: Boolean = false,
    val error: Exception? = null,
    val user: User? = null,
    val lightsaber: Boolean = false,
) {
    data class ProgressState(
        val aired: Int,
        val plays: Int?,
        val playsWithoutSpecials: Int?,
        val playsDistinctWithoutSpecials: Int?,
        val inWatchlist: Boolean,
        val inLists: Boolean,
        val watchedEpisodes: Int = 0,
    ) {
        val progressStep: Int
            get() {
                if (aired <= 0) return 0
                val percentage = watchedEpisodes.coerceAtMost(aired) * 100 / aired
                return percentage / PROGRESS_STEP * PROGRESS_STEP
            }

        val isWatched: Boolean
            get() = playsWithoutSpecials != null && playsWithoutSpecials > 0 && playsWithoutSpecials >= aired

        val isEveryEpisodeWatched: Boolean
            get() = aired > 0 &&
                playsDistinctWithoutSpecials != null &&
                playsDistinctWithoutSpecials >= aired

        val isWatching: Boolean
            get() = playsWithoutSpecials != null && playsWithoutSpecials > 0 && playsWithoutSpecials < aired

        val unwatchedCount: Int
            get() = when {
                playsWithoutSpecials != null -> aired - playsWithoutSpecials
                else -> aired
            }

        private companion object {
            const val PROGRESS_STEP = 10
        }
    }

    data class UserRatingsState(
        val rating: UserRating? = null,
        val loading: LoadingState = LoadingState.Idle,
    )
}
