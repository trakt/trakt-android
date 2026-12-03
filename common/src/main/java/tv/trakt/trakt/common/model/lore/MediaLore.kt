package tv.trakt.trakt.common.model.lore

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.networking.api.v3.model.V3MediaLoreResponse

@Immutable
data class MediaLore(
    val kind: Kind?,
    val setup: ImmutableList<String>,
    val watchFirst: WatchFirst?,
    val earlier: ImmutableList<LoreTitle>,
    val attribution: String?,
    val locked: Locked?,
    val lore: ImmutableList<String>,
    val previously: ImmutableList<Recap>,
) {
    enum class Kind(
        val value: String,
    ) {
        Series("series"),
        Adaptation("adaptation"),
        RichWorld("rich_world"),
        TrueStory("true_story"),
        Standalone("standalone"),
    }

    enum class Verdict(
        val value: String,
    ) {
        Required("required"),
        Helpful("helpful"),
        NotNeeded("not_needed"),
    }

    @Immutable
    data class WatchFirst(
        val verdict: Verdict,
        val note: String,
        val movies: ImmutableList<LoreTitle>,
        val shows: ImmutableList<LoreTitle>,
    )

    @Immutable
    data class Locked(
        val lore: Int,
        val previously: Int,
    )

    @Immutable
    data class Recap(
        val title: LoreTitle,
        val summary: String,
    )

    /**
     * Shows the lore points to, deduplicated, must-watch shows first.
     */
    val shows: ImmutableList<LoreTitle>
        get() = (watchFirst?.shows.orEmpty() + previously.map { it.title }.filter { it.type == MediaType.Show })
            .distinctBy { it.id }
            .toImmutableList()

    companion object {
        fun fromDto(dto: V3MediaLoreResponse): MediaLore {
            val watchFirst = dto.watchFirst?.let { watchFirst ->
                val verdict = Verdict.entries.firstOrNull { it.value == watchFirst.verdict }
                    ?: return@let null
                WatchFirst(
                    verdict = verdict,
                    note = watchFirst.note,
                    movies = watchFirst.movies.map { LoreTitle.fromDto(MediaType.Movie, it) }.toImmutableList(),
                    shows = watchFirst.shows.orEmpty().map { LoreTitle.fromDto(MediaType.Show, it) }.toImmutableList(),
                )
            }

            val previouslyMovies = dto.previously.orEmpty().map {
                Recap(
                    title = LoreTitle.fromDto(MediaType.Movie, it.movie),
                    summary = it.summary,
                )
            }
            val previouslyShows = dto.previouslyShows.orEmpty().map {
                Recap(
                    title = LoreTitle.fromDto(MediaType.Show, it.show),
                    summary = it.summary,
                )
            }

            return MediaLore(
                kind = Kind.entries.firstOrNull { it.value == dto.kind },
                setup = dto.setup.toImmutableList(),
                watchFirst = watchFirst,
                earlier = dto.earlier.map { LoreTitle.fromDto(MediaType.Movie, it) }.toImmutableList(),
                attribution = dto.attribution
                    ?.takeIf { it.isNotBlank() }
                    ?.let { if (it.startsWith("http")) it else "https://$it" },
                locked = dto.locked?.let { Locked(lore = it.lore, previously = it.previously) },
                lore = dto.lore.orEmpty().toImmutableList(),
                previously = mergeByYear(previouslyMovies, previouslyShows).toImmutableList(),
            )
        }

        /**
         * Keeps the API order of films and of shows, and places a show before a film only when it
         * started in an earlier year.
         */
        fun <T> mergeByYear(
            films: List<T>,
            shows: List<T>,
            year: (T) -> Int?,
        ): List<T> {
            val film = films.firstOrNull() ?: return shows
            val show = shows.firstOrNull() ?: return films

            val filmYear = year(film)
            val showYear = year(show)
            val isShowFirst = filmYear != null && showYear != null && showYear < filmYear

            return when {
                isShowFirst -> listOf(show) + mergeByYear(films, shows.drop(1), year)
                else -> listOf(film) + mergeByYear(films.drop(1), shows, year)
            }
        }

        private fun mergeByYear(
            films: List<Recap>,
            shows: List<Recap>,
        ): List<Recap> {
            return mergeByYear(films, shows) { it.title.year }
        }
    }
}

@Immutable
data class LoreTitle(
    val id: TraktId,
    val slug: SlugId,
    val type: MediaType,
    val title: String,
    val year: Int?,
    val posterUrl: String?,
) {
    val key: String
        get() = "${type.value}-${id.value}"

    companion object {
        fun fromDto(
            type: MediaType,
            dto: V3MediaLoreResponse.V3LoreTitle,
        ): LoreTitle {
            val id = TraktId(dto.id.toInt())
            val images = when (type) {
                MediaType.Show -> Images.forShow(id)
                MediaType.Movie, MediaType.Season, MediaType.Episode -> Images.forMovie(id)
            }
            return LoreTitle(
                id = id,
                slug = SlugId(dto.slug),
                type = type,
                title = dto.title,
                year = dto.year,
                posterUrl = dto.poster?.let { images.getPosterUrl(Images.Size.Thumb) },
            )
        }
    }
}
