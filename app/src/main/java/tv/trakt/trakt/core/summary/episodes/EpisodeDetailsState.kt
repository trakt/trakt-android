package tv.trakt.trakt.core.summary.episodes

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.StringResource
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.model.CastPerson
import tv.trakt.trakt.common.model.CrewPerson
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.networking.EpisodeStatsDto
import tv.trakt.trakt.core.summary.episodes.model.EpisodeDetailsMode
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity
import tv.trakt.trakt.core.summary.ui.people.PeopleMode

@Immutable
internal data class EpisodeDetailsState(
    val show: Show? = null,
    val episode: Episode? = null,
    val episodeRatings: ExternalRating? = null,
    val episodeUserRating: UserRatingsState? = null,
    val episodeProgress: ProgressState? = null,
    val episodeCreator: Person? = null,
    val episodeTranslation: MediaTranslation? = null,
    val episodeSocials: ImmutableList<MediaSocialActivity>? = null,
    val seasonEpisodes: ImmutableList<Episode> = EmptyImmutableList,
    val infoTab: InfoState = InfoState(),
    val mode: EpisodeDetailsMode = EpisodeDetailsMode.Info,
    val peopleMode: PeopleMode = PeopleMode.Cast,
    val loading: LoadingState = LoadingState.Idle,
    val loadingProgress: LoadingState = LoadingState.Idle,
    val info: StringResource? = null,
    val error: Exception? = null,
    val user: User? = null,
) {
    private val episodeIndex: Int
        get() = seasonEpisodes.indexOfFirst { it.ids.trakt == episode?.ids?.trakt }

    val previousEpisode: Episode?
        get() = episodeIndex.takeIf { it > 0 }?.let { seasonEpisodes[it - 1] }

    val nextEpisode: Episode?
        get() = episodeIndex.takeIf { it >= 0 }?.let { seasonEpisodes.getOrNull(it + 1) }

    val spoilersHidden: Boolean
        get() = user?.settings?.hideSpoilers == true && episodeProgress?.watched != true

    data class ProgressState(
        val plays: Int?,
    ) {
        val watched: Boolean
            get() = (plays ?: 0) > 0
    }

    @Immutable
    data class InfoState(
        val cast: ImmutableList<CastPerson> = EmptyImmutableList,
        val supporting: ImmutableList<CastPerson> = EmptyImmutableList,
        val crew: ImmutableList<CrewPerson> = EmptyImmutableList,
        val peopleLoading: Boolean = false,
        val stats: EpisodeStatsDto? = null,
        val statsLoading: Boolean = false,
    )

    data class UserRatingsState(
        val rating: UserRating? = null,
        val loading: LoadingState = LoadingState.Idle,
    )
}
