package tv.trakt.trakt.common.data.remote

import tv.trakt.trakt.common.data.dto.FollowedPersonDto
import tv.trakt.trakt.common.data.dto.FollowedPersonTitleDto
import tv.trakt.trakt.common.data.dto.SuggestedPeopleDto
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.networking.api.people.PeopleFollowApi

class PeopleFollowRemoteSource(
    private val api: PeopleFollowApi,
) {
    suspend fun followPerson(personId: TraktId) {
        api.followPerson(personId)
    }

    suspend fun unfollowPerson(personId: TraktId) {
        api.unfollowPerson(personId)
    }

    suspend fun getFollowedPeople(): List<FollowedPersonDto> {
        return api.getFollowedPeople()
    }

    suspend fun getFollowedPeopleTitles(limit: Int): List<FollowedPersonTitleDto> {
        return api.getFollowedPeopleTitles(limit)
    }

    suspend fun getSuggestedPeople(): SuggestedPeopleDto {
        return api.getSuggestedPeople()
    }

    suspend fun hideSuggestedPerson(personId: TraktId) {
        api.hideSuggestedPerson(personId)
    }

    suspend fun unhideSuggestedPerson(personId: TraktId) {
        api.unhideSuggestedPerson(personId)
    }
}
