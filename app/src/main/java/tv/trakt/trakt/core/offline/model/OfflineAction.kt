package tv.trakt.trakt.core.offline.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId

/**
 * A tracking action taken without a connection, stored until it can be replayed.
 * [mediaKey] identifies the target within the action's domain: a newer action replaces a queued
 * one with the same domain and key. A history addition is the exception: it replaces only an
 * identical queued addition, so an earlier removal and plays on other dates are kept.
 */
@Serializable
internal sealed interface OfflineAction {
    val type: OfflineActionType
    val mediaKey: String

    @Serializable
    sealed interface Watchlist : OfflineAction

    @Serializable
    sealed interface Favorites : OfflineAction

    @Serializable
    sealed interface MediaHistory : OfflineAction

    @Serializable
    sealed interface EpisodeHistory : OfflineAction

    @Serializable
    @SerialName("watchlist_add_movie")
    data class AddMovieToWatchlist(
        val movie: Movie,
    ) : Watchlist {
        override val type get() = OfflineActionType.WatchlistAdd
        override val mediaKey get() = movieKey(movie.ids.trakt)
    }

    @Serializable
    @SerialName("watchlist_remove_movie")
    data class RemoveMovieFromWatchlist(
        val movieId: TraktId,
    ) : Watchlist {
        override val type get() = OfflineActionType.WatchlistRemove
        override val mediaKey get() = movieKey(movieId)
    }

    @Serializable
    @SerialName("watchlist_add_show")
    data class AddShowToWatchlist(
        val show: Show,
    ) : Watchlist {
        override val type get() = OfflineActionType.WatchlistAdd
        override val mediaKey get() = showKey(show.ids.trakt)
    }

    @Serializable
    @SerialName("watchlist_remove_show")
    data class RemoveShowFromWatchlist(
        val showId: TraktId,
    ) : Watchlist {
        override val type get() = OfflineActionType.WatchlistRemove
        override val mediaKey get() = showKey(showId)
    }

    @Serializable
    @SerialName("favorites_add_movie")
    data class AddMovieToFavorites(
        val movie: Movie,
    ) : Favorites {
        override val type get() = OfflineActionType.FavoritesAdd
        override val mediaKey get() = movieKey(movie.ids.trakt)
    }

    @Serializable
    @SerialName("favorites_remove_movie")
    data class RemoveMovieFromFavorites(
        val movieId: TraktId,
    ) : Favorites {
        override val type get() = OfflineActionType.FavoritesRemove
        override val mediaKey get() = movieKey(movieId)
    }

    @Serializable
    @SerialName("favorites_add_show")
    data class AddShowToFavorites(
        val show: Show,
    ) : Favorites {
        override val type get() = OfflineActionType.FavoritesAdd
        override val mediaKey get() = showKey(show.ids.trakt)
    }

    @Serializable
    @SerialName("favorites_remove_show")
    data class RemoveShowFromFavorites(
        val showId: TraktId,
    ) : Favorites {
        override val type get() = OfflineActionType.FavoritesRemove
        override val mediaKey get() = showKey(showId)
    }

    @Serializable
    @SerialName("rating_post")
    data class PostRating(
        val mediaType: MediaType,
        val mediaId: TraktId,
        val rating: Int,
    ) : OfflineAction {
        override val type get() = if (rating > 0) OfflineActionType.RatingAdd else OfflineActionType.RatingRemove
        override val mediaKey get() = "${mediaType.value}:${mediaId.value}"
    }

    @Serializable
    @SerialName("history_add_movie")
    data class AddMovieToHistory(
        val movieId: TraktId,
        val watchedAt: String,
    ) : MediaHistory {
        override val type get() = OfflineActionType.HistoryAdd
        override val mediaKey get() = movieKey(movieId)
    }

    @Serializable
    @SerialName("history_remove_movie")
    data class RemoveMovieFromHistory(
        val movieId: TraktId,
    ) : MediaHistory {
        override val type get() = OfflineActionType.HistoryRemove
        override val mediaKey get() = movieKey(movieId)
    }

    @Serializable
    @SerialName("history_remove_movie_play")
    data class RemoveMoviePlay(
        val movieId: TraktId,
        val playId: Long,
    ) : MediaHistory {
        override val type get() = OfflineActionType.HistoryRemove
        override val mediaKey get() = playKey(playId)
    }

    @Serializable
    @SerialName("history_add_show")
    data class AddShowToHistory(
        val showId: TraktId,
        val watchedAt: String,
        val watchAgain: Boolean,
    ) : MediaHistory {
        override val type get() = OfflineActionType.HistoryAdd
        override val mediaKey get() = showKey(showId)
    }

    @Serializable
    @SerialName("history_remove_show")
    data class RemoveShowFromHistory(
        val showId: TraktId,
    ) : MediaHistory {
        override val type get() = OfflineActionType.HistoryRemove
        override val mediaKey get() = showKey(showId)
    }

    @Serializable
    @SerialName("history_add_episode")
    data class AddEpisodeToHistory(
        val episodeId: TraktId,
        val watchedAt: String,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryAdd
        override val mediaKey get() = episodeKey(episodeId)
    }

    @Serializable
    @SerialName("history_add_show_episode")
    data class AddShowEpisodeToHistory(
        val showId: TraktId,
        val season: Int,
        val episode: Int,
        val watchedAt: String,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryAdd
        override val mediaKey get() = "${showKey(showId)}:$season:$episode"
    }

    @Serializable
    @SerialName("history_add_episodes")
    data class AddEpisodesToHistory(
        val episodeIds: List<TraktId>,
        val watchedAt: String,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryAdd
        override val mediaKey get() = episodesKey(episodeIds)
    }

    @Serializable
    @SerialName("history_add_dated_episodes")
    data class AddDatedEpisodesToHistory(
        val episodes: List<Pair<TraktId, String>>,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryAdd
        override val mediaKey get() = episodesKey(episodes.map { it.first })
    }

    @Serializable
    @SerialName("history_remove_episode")
    data class RemoveEpisodeFromHistory(
        val episodeId: TraktId,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryRemove
        override val mediaKey get() = episodeKey(episodeId)
    }

    @Serializable
    @SerialName("history_remove_episodes")
    data class RemoveEpisodesFromHistory(
        val episodeIds: List<TraktId>,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryRemove
        override val mediaKey get() = episodesKey(episodeIds)
    }

    @Serializable
    @SerialName("history_remove_season")
    data class RemoveSeasonFromHistory(
        val seasonId: TraktId,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryRemove
        override val mediaKey get() = "season:${seasonId.value}"
    }

    @Serializable
    @SerialName("history_remove_episode_play")
    data class RemoveEpisodePlay(
        val episodeId: TraktId,
        val playId: Long,
    ) : EpisodeHistory {
        override val type get() = OfflineActionType.HistoryRemove
        override val mediaKey get() = playKey(playId)
    }
}

private fun movieKey(id: TraktId) = "movie:${id.value}"

private fun showKey(id: TraktId) = "show:${id.value}"

private fun episodeKey(id: TraktId) = "episode:${id.value}"

private fun playKey(id: Long) = "play:$id"

private fun episodesKey(ids: Collection<TraktId>) = "episodes:${ids.map { it.value }.sorted().joinToString(",")}"
