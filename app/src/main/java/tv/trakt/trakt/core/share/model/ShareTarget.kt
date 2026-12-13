package tv.trakt.trakt.core.share.model

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.Config.WEB_V3_BASE_URL
import tv.trakt.trakt.common.Config.webListUrl
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.User

internal const val LIST_SHARE_SOURCE = "user-list"

@Immutable
internal data class ShareTarget(
    val title: String,
    val url: String,
    val source: String,
    val type: String? = null,
    val image: Image? = null,
) {
    @Immutable
    data class Image(
        val type: MediaType,
        val slug: SlugId,
    )
}

internal fun Movie.toShareTarget(source: String): ShareTarget {
    return ShareTarget(
        title = title,
        url = "${WEB_V3_BASE_URL}movies/${ids.slug.value}",
        source = source,
        type = MediaType.Movie.value,
        image = ShareTarget.Image(MediaType.Movie, ids.slug),
    )
}

internal fun Show.toShareTarget(source: String): ShareTarget {
    return ShareTarget(
        title = title,
        url = showUrl(),
        source = source,
        type = MediaType.Show.value,
        image = ShareTarget.Image(MediaType.Show, ids.slug),
    )
}

internal fun Show.toSeasonShareTarget(
    season: Int,
    label: String,
    source: String,
): ShareTarget {
    return ShareTarget(
        title = label,
        url = "${showUrl()}/seasons/$season",
        source = source,
        type = MediaType.Season.value,
    )
}

internal fun Show.toEpisodeShareTarget(
    season: Int,
    episode: Int,
    label: String,
    source: String,
): ShareTarget {
    return ShareTarget(
        title = label,
        url = "${showUrl()}/seasons/$season/episodes/$episode",
        source = source,
        type = MediaType.Episode.value,
    )
}

internal fun Person.toShareTarget(source: String): ShareTarget {
    return ShareTarget(
        title = name,
        url = "${WEB_V3_BASE_URL}people/${ids.slug.value}",
        source = source,
    )
}

internal fun User.toShareTarget(
    source: String,
    type: String,
): ShareTarget {
    return ShareTarget(
        title = displayName,
        url = "${WEB_V3_BASE_URL}profile/${ids.slug.value}",
        source = source,
        type = type,
    )
}

internal fun User.toListShareTarget(
    listSlug: SlugId,
    listName: String,
    source: String,
): ShareTarget {
    return ShareTarget(
        title = listName,
        url = webListUrl(
            userId = ids.slug.value,
            listId = listSlug.value,
        ),
        source = source,
    )
}

private fun Show.showUrl(): String = "${WEB_V3_BASE_URL}shows/${ids.slug.value}"
