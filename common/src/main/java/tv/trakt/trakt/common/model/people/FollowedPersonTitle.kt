package tv.trakt.trakt.common.model.people

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.data.dto.FollowedPersonTitleDto
import tv.trakt.trakt.common.helpers.extensions.toLocalDay
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import java.time.LocalDate

@Immutable
sealed class FollowedPersonTitle {
    abstract val people: ImmutableList<Person>
    abstract val id: TraktId
    abstract val title: String
    abstract val images: Images?
    abstract val releaseDate: LocalDate?

    val key: String
        get() = when (this) {
            is MovieTitle -> "movie_${id.value}"
            is ShowTitle -> "show_${id.value}"
        }

    @Immutable
    data class MovieTitle(
        val movie: Movie,
        override val people: ImmutableList<Person>,
    ) : FollowedPersonTitle() {
        override val id: TraktId
            get() = movie.ids.trakt

        override val title: String
            get() = movie.title

        override val images: Images?
            get() = movie.images

        override val releaseDate: LocalDate?
            get() = movie.released
    }

    @Immutable
    data class ShowTitle(
        val show: Show,
        override val people: ImmutableList<Person>,
    ) : FollowedPersonTitle() {
        override val id: TraktId
            get() = show.ids.trakt

        override val title: String
            get() = show.title

        override val images: Images?
            get() = show.images

        override val releaseDate: LocalDate?
            get() = show.releasedAt?.toLocalDay()
    }

    companion object {
        fun fromDto(dto: FollowedPersonTitleDto): FollowedPersonTitle? {
            val people = dto.people
                .map { Person.fromDto(it.person) }
                .toImmutableList()

            dto.movie?.let { return MovieTitle(movie = Movie.fromDto(it), people = people) }
            dto.show?.let { return ShowTitle(show = Show.fromDto(it), people = people) }
            return null
        }
    }
}
