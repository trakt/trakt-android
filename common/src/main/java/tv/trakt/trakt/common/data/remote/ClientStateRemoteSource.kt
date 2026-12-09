package tv.trakt.trakt.common.data.remote

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import tv.trakt.trakt.common.networking.api.v3.V3UserApi

class ClientStateRemoteSource(
    private val v3UserApi: V3UserApi,
) {
    suspend fun getClientState(): JsonObject {
        return v3UserApi.getClientState()
    }

    suspend fun patchClientState(
        key: String,
        value: JsonElement,
    ) {
        v3UserApi.patchClientState(key, value)
    }
}
