package tv.trakt.trakt.core.summary.lore.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore

@Immutable
internal data class LoreItem(
    val title: LoreTitle,
    val seen: Boolean,
)

/**
 * Splits the earlier titles of a lore into must-watch and optional ones, each merged by year, and
 * marks the ones the user has seen.
 */
@Immutable
internal data class LoreProgress(
    val mustWatch: ImmutableList<LoreItem>,
    val optional: ImmutableList<LoreItem>,
) {
    val seenCount: Int
        get() = mustWatch.count { it.seen }

    val nextUp: LoreItem?
        get() = mustWatch.firstOrNull { !it.seen }

    val optionalMovies: List<LoreItem>
        get() = optional.filter { it.title.type == MediaType.Movie }

    val hasMustWatchShows: Boolean
        get() = mustWatch.any { it.title.type == MediaType.Show }

    companion object {
        fun from(
            lore: MediaLore,
            watched: LoreWatched,
        ): LoreProgress {
            val mustWatchMovieIds = lore.watchFirst?.movies.orEmpty().map { it.id }.toSet()
            val mustWatchShowIds = lore.watchFirst?.shows.orEmpty().map { it.id }.toSet()

            val (mustWatchMovies, optionalMovies) = lore.earlier.partition { it.id in mustWatchMovieIds }
            val mustWatchShows = lore.watchFirst?.shows.orEmpty()
            val optionalShows = lore.previously
                .map { it.title }
                .filter { it.type == MediaType.Show && it.id !in mustWatchShowIds }

            fun List<LoreTitle>.toItems() = map { LoreItem(title = it, seen = watched.isSeen(it)) }

            return LoreProgress(
                mustWatch = MediaLore.mergeByYear(
                    films = mustWatchMovies.toItems(),
                    shows = mustWatchShows.toItems(),
                    year = { it.title.year },
                ).toImmutableList(),
                optional = MediaLore.mergeByYear(
                    films = optionalMovies.toItems(),
                    shows = optionalShows.toItems(),
                    year = { it.title.year },
                ).toImmutableList(),
            )
        }
    }
}

@Immutable
internal data class LoreWatched(
    val movieIds: ImmutableSet<TraktId>,
    val showIds: ImmutableSet<TraktId>,
) {
    fun isSeen(title: LoreTitle): Boolean {
        return when (title.type) {
            MediaType.Show -> title.id in showIds
            MediaType.Movie, MediaType.Season, MediaType.Episode -> title.id in movieIds
        }
    }

    companion object {
        val None = LoreWatched(
            movieIds = persistentSetOf(),
            showIds = persistentSetOf(),
        )
    }
}

internal fun MediaLore.isMustWatch(title: LoreTitle): Boolean {
    val watchFirst = watchFirst ?: return false
    return when (title.type) {
        MediaType.Show -> watchFirst.shows.any { it.id == title.id }
        MediaType.Movie, MediaType.Season, MediaType.Episode -> watchFirst.movies.any { it.id == title.id }
    }
}
