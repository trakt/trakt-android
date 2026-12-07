package tv.trakt.trakt.common.core.streamings.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.streamings.helpers.PopularStreamingServices
import tv.trakt.trakt.common.model.streamings.StreamingSource

private const val SIMPLE_SERVICE_LIMIT = 5

private val WellKnownServices = mapOf(
    "amazon" to listOf("amazon_prime", "amazon_prime_video", "amazon_prime_video_with_ads"),
    "crunchyroll" to listOf("crunchyroll"),
    "disneyPlus" to listOf("disney_plus"),
    "fandango" to listOf("fandango"),
    "googlePlayMovies" to listOf("google_play_movies"),
    "hulu" to listOf("hulu"),
    "netflix" to listOf("netflix"),
    "paramountPlus" to listOf("paramount_plus"),
    "peacock" to listOf("peacock"),
    "plex" to listOf("plex"),
    "rakutenTv" to listOf("rakuten_tv"),
    "youtube" to listOf("youtube"),
)

private val PopularServicesOrder = PopularStreamingServices.toList()

/**
 * Streaming services offered by the availability filter for the user's country.
 * [all] lists every service, purchase services last. [top] groups services of one brand
 * (for example every Netflix plan) and holds the user's favorites, or the most popular brands.
 */
@Immutable
data class StreamingServiceOptions(
    val all: ImmutableList<StreamingSource> = persistentListOf(),
    val top: ImmutableList<Brand> = persistentListOf(),
    val hasFavorites: Boolean = false,
) {
    @Immutable
    data class Brand(
        val name: String,
        val slugs: ImmutableList<String>,
    )

    fun nameOf(slug: String): String {
        return all.firstOrNull { it.source == slug }?.name ?: slug
    }

    fun logoSourceOf(slugs: Collection<String>): StreamingSource? {
        val sources = slugs.mapNotNull { slug -> all.firstOrNull { it.source == slug } }
        return sources.firstOrNull { !it.images.logo.isNullOrBlank() } ?: sources.firstOrNull()
    }

    fun brandOf(slugs: Collection<String>): Brand? {
        return top.firstOrNull { it.slugs.toSet() == slugs.toSet() }
    }

    companion object {
        fun build(
            countryCode: String,
            favorites: List<String>,
            sources: List<StreamingSource>,
        ): StreamingServiceOptions {
            val (purchaseServices, services) = sources.partition { it.isPurchase }
            val favoriteBrands = toFavoriteBrands(favorites, services, countryCode)

            return StreamingServiceOptions(
                all = (services.sortedByPopularity() + purchaseServices.sortedByPopularity()).toImmutableList(),
                top = favoriteBrands.ifEmpty { toBrands(services) }
                    .take(SIMPLE_SERVICE_LIMIT)
                    .toImmutableList(),
                hasFavorites = favorites.isNotEmpty(),
            )
        }
    }
}

private fun List<StreamingSource>.sortedByPopularity(): List<StreamingSource> {
    return sortedWith(
        compareBy<StreamingSource> { source ->
            PopularServicesOrder.indexOf(source.source).takeIf { it >= 0 } ?: PopularServicesOrder.size
        }.thenBy { it.source },
    )
}

private fun toFavoriteBrands(
    favorites: List<String>,
    services: List<StreamingSource>,
    countryCode: String,
): List<StreamingServiceOptions.Brand> {
    val bySlug = services.associateBy { it.source }
    val prefix = "$countryCode-"
    val favoriteServices = favorites.mapNotNull { favorite ->
        when {
            favorite.startsWith(prefix) -> bySlug[favorite.removePrefix(prefix)]
            else -> bySlug[favorite]
        }
    }
    return toBrands(favoriteServices)
}

private fun toBrands(services: List<StreamingSource>): List<StreamingServiceOptions.Brand> {
    return services
        .sortedByPopularity()
        .groupBy { brandKey(it.source) }
        .values
        .map { group ->
            StreamingServiceOptions.Brand(
                name = group.first().name,
                slugs = group.map { it.source }.toImmutableList(),
            )
        }
}

private fun brandKey(source: String): String {
    val segments = source.split('_')
    return WellKnownServices.entries
        .firstOrNull { (_, slugs) -> slugs.any { segments.containsSegments(it.split('_')) } }
        ?.key
        ?: source
}

private fun List<String>.containsSegments(slugSegments: List<String>): Boolean {
    return indices.any { index ->
        slugSegments.withIndex().all { (offset, segment) -> getOrNull(index + offset) == segment }
    }
}
