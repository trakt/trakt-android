package tv.trakt.trakt.common.networking.api.v3.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.networking.ShowDto

@Immutable
@Serializable
data class V3ShowRecommendationResponse(
    val show: ShowDto,
    val sources: List<V3RecommendationSource>? = null,
    @SerialName("followed_people")
    val followedPeople: List<V3FollowedPersonCredit>? = null,
)
