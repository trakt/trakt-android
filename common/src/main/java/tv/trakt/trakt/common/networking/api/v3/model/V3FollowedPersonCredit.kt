package tv.trakt.trakt.common.networking.api.v3.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.networking.PersonDto

@Immutable
@Serializable
data class V3FollowedPersonCredit(
    val person: PersonDto,
)
