package tv.trakt.trakt.common.networking.api.v3.model

import kotlinx.serialization.Serializable

@Serializable
data class V3EmailRequest(
    val account: Account,
) {
    @Serializable
    data class Account(
        val email: String,
    )
}
