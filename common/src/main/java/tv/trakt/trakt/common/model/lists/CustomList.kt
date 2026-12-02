package tv.trakt.trakt.common.model.lists

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.helpers.extensions.toZonedDateTime
import tv.trakt.trakt.common.helpers.serializers.ZonedDateTimeSerializer
import tv.trakt.trakt.common.model.Ids
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.sorting.Sorting
import tv.trakt.trakt.common.model.toSlugId
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.common.networking.LikedListDto
import tv.trakt.trakt.common.networking.ListDto
import tv.trakt.trakt.common.networking.SearchListDto
import tv.trakt.trakt.resources.R
import java.time.ZonedDateTime

private val KNOWN_ORIGIN_NAMES = mapOf(
    "mdblist" to "MDBList",
)

@Immutable
@Serializable
data class CustomList(
    val ids: Ids,
    val name: String,
    val description: String?,
    val privacy: Privacy?,
    val shareLink: String?,
    val type: Type?,
    val displayNumbers: Boolean?,
    val allowComments: Boolean?,
    @Serializable(ZonedDateTimeSerializer::class)
    val createdAt: ZonedDateTime,
    @Serializable(ZonedDateTimeSerializer::class)
    val updatedAt: ZonedDateTime,
    val likes: Int?,
    val itemCount: Int? = null,
    val images: Images?,
    val user: User,
    val sorting: Sorting? = null,
    val staleOrigin: StaleOrigin? = null,
    val convertedTo: Ids? = null,
) {
    @Immutable
    @Serializable
    data class StaleOrigin(
        val name: String,
        val url: String?,
    ) {
        val displayName: String
            get() = KNOWN_ORIGIN_NAMES[name.lowercase()] ?: name
    }

    @Serializable
    enum class Type(
        val value: String,
    ) {
        All("all"),
        List("list"),
        Personal("personal"),
        Official("official"),
        Watchlist("watchlist"),
        Favorites("favorites"),
        ;

        companion object {
            fun fromString(value: String?): Type? {
                return entries.find { it.value == value }
            }
        }
    }

    @Serializable
    enum class Privacy(
        val value: String,
        @param:StringRes val displayRes: Int,
        @param:StringRes val displayInfoRes: Int,
    ) {
        Public("public", R.string.text_list_public, R.string.text_list_public_info),
        Private("private", R.string.text_list_private, R.string.text_list_private_info),
        ;

        companion object {
            fun fromString(value: String?): Privacy? {
                return entries.find { it.value == value }
            }
        }
    }

    companion object {
        fun fromDto(dto: ListDto): CustomList {
            return CustomList(
                ids = Ids(
                    trakt = TraktId(dto.ids.trakt),
                    slug = SlugId(dto.ids.slug),
                ),
                name = dto.name,
                description = dto.description,
                privacy = Privacy.fromString(dto.privacy),
                shareLink = dto.shareLink,
                type = Type.fromString(dto.type.lowercase()),
                displayNumbers = dto.displayNumbers,
                allowComments = dto.allowComments,
                createdAt = dto.createdAt.toZonedDateTime(),
                updatedAt = dto.updatedAt.toZonedDateTime(),
                likes = dto.likes,
                itemCount = dto.itemCount,
                images = dto.images?.let {
                    Images(
                        posters = it.posters
                            .distinct()
                            .toImmutableList(),
                    )
                },
                user = User.fromDto(dto.user),
                sorting = Sorting.fromValues(
                    sortBy = dto.sortBy,
                    sortHow = dto.sortHow.value,
                ),
                staleOrigin = dto.staleOrigin?.let { StaleOrigin(name = it.name, url = it.url) },
                convertedTo = dto.convertedTo?.let { Ids(trakt = TraktId(it.ids.trakt), slug = SlugId(it.ids.slug)) },
            )
        }

        fun fromDto(dto: SearchListDto): CustomList {
            return CustomList(
                ids = Ids(
                    trakt = TraktId(dto.ids.trakt),
                    slug = SlugId(dto.ids.slug),
                ),
                name = dto.name,
                description = dto.description,
                privacy = Privacy.fromString(dto.privacy),
                shareLink = dto.shareLink,
                type = Type.fromString(dto.type.lowercase()),
                displayNumbers = dto.displayNumbers,
                allowComments = dto.allowComments,
                createdAt = dto.createdAt.toZonedDateTime(),
                updatedAt = dto.updatedAt.toZonedDateTime(),
                likes = dto.likes,
                itemCount = dto.itemCount,
                images = dto.images?.let {
                    Images(
                        posters = it.posters
                            .distinct()
                            .toImmutableList(),
                    )
                },
                user = User.fromDto(dto.user),
                staleOrigin = dto.staleOrigin?.let { StaleOrigin(name = it.name, url = it.url) },
                convertedTo = dto.convertedTo?.let { Ids(trakt = TraktId(it.ids.trakt), slug = SlugId(it.ids.slug)) },
            )
        }

        fun fromDto(dto: LikedListDto): CustomList {
            val list = dto.list
            return CustomList(
                ids = Ids(
                    trakt = requireNotNull(list?.ids?.trakt?.toTraktId()),
                    slug = list.ids.slug.toSlugId(),
                ),
                name = list.name ?: "",
                description = list.description,
                privacy = Privacy.fromString(list.privacy),
                shareLink = list.shareLink,
                type = Type.fromString(list.type?.lowercase()),
                displayNumbers = list.displayNumbers,
                allowComments = list.allowComments,
                createdAt = requireNotNull(list.createdAt?.toZonedDateTime()),
                updatedAt = requireNotNull(list.updatedAt?.toZonedDateTime()),
                likes = list.likes,
                itemCount = list.itemCount,
                images = list.images?.let {
                    Images(
                        posters = it.posters
                            .distinct()
                            .toImmutableList(),
                    )
                },
                user = User.fromDto(requireNotNull(list.user)),
                staleOrigin = list.staleOrigin?.let { StaleOrigin(name = it.name, url = it.url) },
                convertedTo = list.convertedTo?.let { Ids(trakt = TraktId(it.ids.trakt), slug = SlugId(it.ids.slug)) },
            )
        }
    }
}
