package tv.trakt.trakt.core.people.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.data.remote.PeopleRemoteSource
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.networking.PersonShowEpisodeCreditDto
import tv.trakt.trakt.core.summary.people.model.PersonEpisodeCredit

private const val ACTING = "acting"
private const val SELF = "self"
private const val NARRATOR = "narrator"
private val SELF_PATTERNS = listOf("self (", "self -")
private val NARRATOR_PATTERNS = listOf("narrator (")

internal class GetPersonShowEpisodesUseCase(
    private val peopleRemoteSource: PeopleRemoteSource,
) {
    suspend fun getEpisodes(
        personId: TraktId,
        showId: TraktId,
        position: String?,
    ): ImmutableList<PersonEpisodeCredit> {
        val dtos = peopleRemoteSource.getPersonShowEpisodes(personId, showId)
        val credits = position
            ?.lowercase()
            ?.let { dtos.mapNotNull { dto -> dto.toPositionCredit(it) } }
            ?.takeIf { it.isNotEmpty() }
            ?: dtos.map { it.toCredit(characters = it.characters, jobs = it.jobs.values.flatten()) }

        return credits.toImmutableList()
    }
}

private fun PersonShowEpisodeCreditDto.toPositionCredit(position: String): PersonEpisodeCredit? {
    val credit = toCredit(
        characters = characters.filter { toCharacterPosition(it) == position },
        jobs = jobs[position].orEmpty(),
    )
    return credit.takeIf { it.characters.isNotEmpty() || it.jobs.isNotEmpty() }
}

private fun PersonShowEpisodeCreditDto.toCredit(
    characters: List<String>,
    jobs: List<String>,
): PersonEpisodeCredit {
    return PersonEpisodeCredit(
        episode = Episode.fromDto(episode),
        characters = characters.toImmutableList(),
        jobs = jobs.toImmutableList(),
    )
}

private fun toCharacterPosition(character: String): String {
    val value = character.lowercase()
    return when {
        value == SELF || SELF_PATTERNS.any { value.startsWith(it) } -> SELF
        value == NARRATOR || NARRATOR_PATTERNS.any { value.startsWith(it) } -> NARRATOR
        else -> ACTING
    }
}
