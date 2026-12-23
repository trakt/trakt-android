package tv.trakt.trakt.core.people.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.data.remote.PeopleRemoteSource
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.networking.PersonShowEpisodeCreditDto
import tv.trakt.trakt.core.summary.people.helpers.toCharacterPosition
import tv.trakt.trakt.core.summary.people.model.PersonEpisodeCredit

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
