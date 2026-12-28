package tv.trakt.trakt.common.model.people

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.data.dto.FollowedPersonDto
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import java.time.Instant

@Immutable
data class FollowedPerson(
    val person: Person,
    val followedAt: Instant,
) {
    val id: TraktId
        get() = person.ids.trakt

    companion object {
        fun fromDto(dto: FollowedPersonDto): FollowedPerson {
            return FollowedPerson(
                person = Person.fromDto(dto.person),
                followedAt = dto.followedAt.toInstant(),
            )
        }
    }
}
