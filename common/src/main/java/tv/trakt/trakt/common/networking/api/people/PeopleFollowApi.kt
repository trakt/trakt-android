package tv.trakt.trakt.common.networking.api.people

import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import org.openapitools.client.infrastructure.ApiClient
import tv.trakt.trakt.common.data.dto.FollowedPersonDto
import tv.trakt.trakt.common.data.dto.FollowedPersonTitleDto
import tv.trakt.trakt.common.data.dto.SuggestedPeopleDto
import tv.trakt.trakt.common.model.TraktId

class PeopleFollowApi(
    private val baseUrl: String,
    httpClientEngine: HttpClientEngine,
    httpClientConfig: ((HttpClientConfig<*>) -> Unit),
) : ApiClient(
        baseUrl,
        httpClientEngine,
        httpClientConfig,
    ) {
    suspend fun followPerson(personId: TraktId) {
        client.post("${baseUrl}people/${personId.value}/follow")
    }

    suspend fun unfollowPerson(personId: TraktId) {
        client.delete("${baseUrl}people/${personId.value}/follow")
    }

    suspend fun getFollowedPeople(): List<FollowedPersonDto> {
        return client.get("${baseUrl}users/me/following/people").body()
    }

    suspend fun getFollowedPeopleTitles(limit: Int): List<FollowedPersonTitleDto> {
        val response = client.get("${baseUrl}users/me/following/people/titles") {
            parameter("page", 1)
            parameter("limit", limit)
        }
        return response.body()
    }

    suspend fun getSuggestedPeople(): SuggestedPeopleDto {
        return client.get("${baseUrl}recommendations/people").body()
    }

    suspend fun hideSuggestedPerson(personId: TraktId) {
        client.post("${baseUrl}recommendations/people/${personId.value}/hide")
    }

    suspend fun unhideSuggestedPerson(personId: TraktId) {
        client.delete("${baseUrl}recommendations/people/${personId.value}/hide")
    }
}
