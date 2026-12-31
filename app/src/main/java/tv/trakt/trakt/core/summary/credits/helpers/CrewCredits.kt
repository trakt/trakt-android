package tv.trakt.trakt.core.summary.credits.helpers

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.CrewPerson
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.networking.CrewMemberDto
import tv.trakt.trakt.core.summary.credits.model.CrewCredit
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole.CreatedBy
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole.Directing
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole.Writing

private const val DIRECTOR_JOB = "Director"

internal fun Map<String, List<CrewMemberDto>>.toCrewCredits(limit: Int): ImmutableList<CrewCredit> {
    fun members(role: PersonCreditsRole) = get(role.filterKey).orEmpty().map { role to it }

    val directing = members(Directing)
    val directors = directing.filter { (_, member) ->
        member.jobs.any { it.equals(DIRECTOR_JOB, ignoreCase = true) }
    }

    return (members(CreatedBy) + directors + members(Writing) + directing)
        .groupBy { (_, member) -> member.person.ids.trakt }
        .values
        .take(limit)
        .map { credits ->
            val (role, member) = credits.first()
            CrewCredit(
                firstRole = role,
                crew = CrewPerson(
                    person = Person.fromDto(member.person),
                    jobs = credits
                        .flatMap { (_, credit) -> credit.jobs }
                        .distinct()
                        .toImmutableList(),
                    episodesCount = credits.maxOf { (_, credit) -> credit.episodeCount ?: 0 },
                ),
            )
        }
        .toImmutableList()
}
