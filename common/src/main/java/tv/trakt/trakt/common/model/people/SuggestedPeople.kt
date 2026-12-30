package tv.trakt.trakt.common.model.people

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.data.dto.SuggestedPeopleDto
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.recommended.RecommendedPerson

@Immutable
data class SuggestedPeople(
    val source: Source,
    val people: ImmutableList<Suggestion>,
) {
    enum class Source {
        Taste,
        Popular,
    }

    @Immutable
    data class Suggestion(
        val person: Person,
        val role: RecommendedPerson.Role?,
        val watchedCount: Int,
    ) {
        val id: TraktId
            get() = person.ids.trakt
    }

    companion object {
        fun fromDto(dto: SuggestedPeopleDto): SuggestedPeople {
            return SuggestedPeople(
                source = when (dto.source) {
                    "taste" -> Source.Taste
                    else -> Source.Popular
                },
                people = dto.people
                    .map {
                        val person = Person.fromDto(it.person)
                        val role = RecommendedPerson.Role.fromValue(it.role)
                        Suggestion(
                            person = person.copy(
                                knownForDepartment = person.knownForDepartment ?: role?.toDepartment(),
                            ),
                            role = role,
                            watchedCount = it.watchedCount,
                        )
                    }
                    .toImmutableList(),
            )
        }

        private fun RecommendedPerson.Role.toDepartment(): String {
            return when (this) {
                RecommendedPerson.Role.Acting -> "acting"
                RecommendedPerson.Role.Directing -> "directing"
                RecommendedPerson.Role.Making -> "creator"
            }
        }
    }
}
