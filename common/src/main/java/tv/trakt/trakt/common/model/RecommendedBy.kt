package tv.trakt.trakt.common.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendedByItemsResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3RecommendedByResponse

@Immutable
data class RecommendedBy(
    val users: ImmutableList<User>,
    val otherCount: Int,
) {
    val totalCount: Int
        get() = users.size + otherCount

    val hasSharers: Boolean
        get() = totalCount > 0

    companion object {
        fun fromDto(dto: V3RecommendedByResponse): RecommendedBy {
            return RecommendedBy(
                users = dto.users.map(User::fromDto).toImmutableList(),
                otherCount = dto.otherCount,
            )
        }

        fun fromDto(dto: V3RecommendedByItemsResponse.Item): RecommendedBy {
            return RecommendedBy(
                users = dto.users.map(User::fromDto).toImmutableList(),
                otherCount = dto.otherCount,
            )
        }
    }
}
