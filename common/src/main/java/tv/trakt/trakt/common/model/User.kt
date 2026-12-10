package tv.trakt.trakt.common.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.Config
import tv.trakt.trakt.common.data.dto.ListCollaboratorDto
import tv.trakt.trakt.common.model.User.Companion
import tv.trakt.trakt.common.networking.UserCommentsDto
import tv.trakt.trakt.common.networking.UserSettingsDto

@Immutable
@Serializable
data class User(
    val ids: Ids,
    val username: String,
    val name: String?,
    val email: String?,
    val location: String?,
    val about: String?,
    val isPrivate: Boolean,
    val isVip: Boolean,
    val isVipEp: Boolean,
    val isVipOg: Boolean,
    val vipYears: Int?,
    val isDirector: Boolean,
    val images: Images?,
    val streamings: Streamings?,
    val settings: Settings?,
    val veteran: VipVeteran?,
    val joinedAt: String?,
) {
    @Immutable
    @Serializable
    data class Settings(
        val watchOnlyOnce: Boolean,
        val ratingPrompts: Boolean,
        val hideSpoilers: Boolean,
        val coverImage: String?,
        val shareCode: String?,
        val slurm: String?,
        val likedGenres: List<MediaGenre>,
        val dislikedGenres: List<MediaGenre>,
    )

    val isAnyVip: Boolean
        get() = isVip || isVipEp || isVipOg

    val hasAvatar: Boolean
        get() = images?.avatar?.full != null

    val displayName: String
        get() = (name ?: "").ifBlank { username }

    val tier: UserTier
        get() = UserTier.from(isVip = isAnyVip, veteran = veteran)

    @Immutable
    @Serializable
    data class Images(
        val avatar: Image?,
    ) {
        companion object {
            fun forUser(id: TraktId): Images {
                return Images(
                    avatar = Image(full = "${Config.MEDIA_BASE_URL}users/${id.value}/avatar.webp"),
                )
            }
        }
    }

    @Immutable
    @Serializable
    data class Image(
        val full: String?,
    )

    @Immutable
    @Serializable
    data class Streamings(
        val country: String,
        val favorites: List<String>?,
        val isFavoritesOnly: Boolean,
    )

    companion object
}

// The CDN keeps serving a cached avatar after a change, so a new version param skips its copy.
fun User.withAvatarVersion(version: Long?): User {
    if (version == null) return this
    val avatar = images?.avatar?.full ?: return this

    return copy(
        images = images.copy(
            avatar = User.Image(full = "$avatar?v=$version"),
        ),
    )
}

fun Companion.fromDto(dto: UserSettingsDto): User {
    return User(
        ids = Ids(
            trakt = TraktId(dto.user.ids.trakt ?: 0),
            slug = SlugId(dto.user.ids.slug),
        ),
        username = dto.user.username,
        name = dto.user.name ?: "",
        email = dto.user.email,
        location = dto.user.location,
        about = dto.user.about,
        isPrivate = dto.user.private,
        isVip = dto.user.vip,
        isVipEp = dto.user.vipEp,
        isVipOg = dto.user.vipOg,
        vipYears = dto.user.vipYears,
        isDirector = dto.user.director,
        images = dto.user.ids.trakt?.let { User.Images.forUser(TraktId(it)) },
        streamings = dto.browsing?.watchnow?.let {
            User.Streamings(
                country = it.country ?: Config.DEFAULT_COUNTRY_CODE,
                favorites = it.favorites,
                isFavoritesOnly = it.onlyFavorites,
            )
        },
        settings = User.Settings(
            watchOnlyOnce = dto.browsing?.watchOnlyOnce ?: false,
            ratingPrompts = dto.browsing?.showRatingPrompt ?: false,
            hideSpoilers = dto.browsing?.spoilers
                ?.let { listOf(it.episodes, it.movies, it.shows) }
                .orEmpty()
                .any { it?.contains("hide") == true },
            coverImage = dto.user.vipCoverImage,
            shareCode = dto.account.shareCode,
            slurm = dto.account.token,
            likedGenres = dto.browsing?.genres?.favorites
                .orEmpty()
                .mapNotNull(MediaGenre::fromSlug),
            dislikedGenres = dto.browsing?.genres?.disliked
                .orEmpty()
                .mapNotNull(MediaGenre::fromSlug),
        ),
        veteran = null,
        joinedAt = dto.user.joinedAt,
    )
}

fun Companion.fromDto(dto: UserCommentsDto): User {
    return User(
        ids = Ids(
            trakt = dto.ids.trakt.toTraktId(),
            slug = dto.ids.slug?.toSlugId() ?: SlugId(""),
        ),
        username = dto.username,
        name = dto.name ?: "",
        about = dto.about,
        email = null,
        location = dto.location,
        isPrivate = dto.private,
        isVip = dto.vip ?: false,
        isVipEp = dto.vipEp ?: false,
        isVipOg = dto.vipOg ?: false,
        vipYears = dto.vipYears,
        isDirector = dto.director ?: false,
        images = User.Images.forUser(dto.ids.trakt.toTraktId()),
        streamings = null,
        settings = User.Settings(
            watchOnlyOnce = false,
            ratingPrompts = false,
            hideSpoilers = false,
            coverImage = dto.vipCoverImage,
            shareCode = null,
            slurm = null,
            likedGenres = emptyList(),
            dislikedGenres = emptyList(),
        ),
        veteran = VipVeteran.fromDto(dto),
        joinedAt = null,
    )
}

fun Companion.fromDto(dto: ListCollaboratorDto): User {
    val traktId = dto.ids.trakt?.toTraktId()
    return User(
        ids = Ids(
            trakt = traktId ?: TraktId(0),
            slug = SlugId(dto.ids.slug.orEmpty()),
        ),
        username = dto.username,
        name = dto.name.orEmpty(),
        email = null,
        location = dto.location,
        about = dto.about,
        isPrivate = dto.isPrivate,
        isVip = dto.vip ?: false,
        isVipEp = dto.vipEp ?: false,
        isVipOg = dto.vipOg ?: false,
        vipYears = null,
        isDirector = dto.director ?: false,
        images = traktId?.let { User.Images.forUser(it) },
        streamings = null,
        settings = null,
        veteran = null,
        joinedAt = null,
    )
}
