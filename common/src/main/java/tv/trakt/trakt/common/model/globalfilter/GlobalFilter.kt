package tv.trakt.trakt.common.model.globalfilter

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.helpers.extensions.countryLocale
import tv.trakt.trakt.common.helpers.serializers.ImmutableListSerializer
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.MediaStatus
import tv.trakt.trakt.common.model.lists.ParentalGuideCategory
import tv.trakt.trakt.resources.R

@Immutable
@Serializable
data class GlobalFilter(
    val mode: MediaMode,
    @Serializable(with = ImmutableListSerializer::class)
    val genre: ImmutableList<MediaGenre>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val excludedGenres: ImmutableList<MediaGenre>? = null,
    val favoriteGenres: FavoriteGenres? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val subgenre: ImmutableList<String>? = null,
    val years: Pair<Int, Int>? = null,
    val runtime: Pair<Int, Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val availability: ImmutableList<Availability>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val streamingServices: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val certification: ImmutableList<Certification>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val excludedCertifications: ImmutableList<Certification>? = null,
    val region: Region? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val countries: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val excludedCountries: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val statuses: ImmutableList<MediaStatus>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val excludedStatuses: ImmutableList<MediaStatus>? = null,
    val rating: Pair<Int, Int>? = null,
    // Tenths of an IMDb point, so every rating source shares the 0-100 slider scale.
    val imdbRating: Pair<Int, Int>? = null,
    val rtMeter: Pair<Int, Int>? = null,
    val rtUserMeter: Pair<Int, Int>? = null,
    val parentalNudity: Pair<Int, Int>? = null,
    val parentalViolence: Pair<Int, Int>? = null,
    val parentalProfanity: Pair<Int, Int>? = null,
    val parentalAlcohol: Pair<Int, Int>? = null,
    val parentalFrightening: Pair<Int, Int>? = null,
    val hideWatched: Boolean = false,
    val hideWatchlist: Boolean = false,
) {
    @Immutable
    @Serializable
    data class FavoriteGenres(
        @Serializable(with = ImmutableListSerializer::class)
        val genres: ImmutableList<MediaGenre>,
        val excluded: Boolean,
    )

    val includedGenres: List<MediaGenre>?
        get() = mergeGenres(genre, favoriteGenres?.takeUnless { it.excluded })

    val allExcludedGenres: List<MediaGenre>?
        get() = mergeGenres(excludedGenres, favoriteGenres?.takeIf { it.excluded })

    companion object {
        val Default = GlobalFilter(
            mode = MediaMode.Media,
        )

        val FilterableStatuses = persistentListOf(
            MediaStatus.ReturningSeries,
            MediaStatus.Released,
            MediaStatus.Continuing,
            MediaStatus.Upcoming,
            MediaStatus.InProduction,
            MediaStatus.PostProduction,
            MediaStatus.Planned,
            MediaStatus.Ended,
            MediaStatus.Canceled,
            MediaStatus.Rumored,
        )
    }

    init {
        require(years == null || years.first == 0 || (years.first >= 1930 && years.second <= 2040)) {
            "Years must be between 1930 and 2040"
        }

        require(runtime == null || (runtime.first >= 0 && runtime.second <= 500)) {
            "Runtime must be between 0 and 500 minutes"
        }

        require(rating == null || (rating.first >= 0 && rating.second <= 100)) {
            "Rating must be between 0 and 100"
        }
    }

    enum class Availability(
        val slug: String,
        @param:StringRes val displayStringRes: Int,
    ) {
        MyFavorites("favorites", R.string.option_text_my_favorites),
        StreamingNow("subscriptions", R.string.option_text_streaming_now),
        Free("free", R.string.list_title_streaming_free),
        AllDigitalReleases("any", R.string.option_text_all_digital_releases),
        ;

        companion object {
            fun fromSlug(slug: String): Availability? {
                return entries.firstOrNull { it.slug == slug }
            }
        }
    }

    enum class Certification(
        val slug: String,
        @param:StringRes val displayStringRes: Int,
    ) {
        ParentalGuidance("pg,tv-pg", R.string.option_text_certification_parental_guidance),
        Teens("pg-13,tv-14", R.string.option_text_certification_teens),
        Mature("r,tv-ma", R.string.option_text_certification_mature),
        Unrated("nr", R.string.option_text_certification_unrated),
    }

    enum class Region(
        val slug: String,
        @param:StringRes val displayStringRes: Int,
    ) {
        NorthAmerica("us,ca", R.string.option_text_north_america),
        Europe(
            "gb,fr,de,it,es,dk,ie,se,be,ru,no,pl,su,nl,at,fi,ro,gr,rs,hu,is,yu,xc,ch,bg,cz,ee,ua,pt,sk",
            R.string.option_text_europe,
        ),
        Asia("in,jp,kr,hk,cn,th,tw,bd,id,ph,sg", R.string.option_text_asia),
        MiddleEast("tr,ir,il,eg,sa,ae,lb,kw", R.string.option_text_middle_east),
        Oceania("au,nz", R.string.option_text_oceania),
        LatinAmerica("mx,br,ar,cl,co,pe", R.string.option_text_latin_america),
        Africa("za,ng", R.string.option_text_africa),
        ;

        companion object {
            // Defunct codes kept in slugs for the API; ICU resolves them to
            // successor states (SU -> Russia, YU -> Serbia) or has no name (XC).
            private val defunctCountryCodes = setOf("su", "yu", "xc")

            // Smart lists saved before these codes were added still hold the shorter slugs.
            private val addedCountryCodes = setOf("xc", "pt", "sk", "ph", "sg", "sa", "ae", "lb", "kw", "pe", "ng")

            // Country-only locales: passing the code as language triggers legacy
            // ISO 639 remapping (e.g. "in" -> "id").
            val AllLocales = entries
                .flatMap { it.slug.split(',') }
                .filterNot { it in defunctCountryCodes }
                .map { code -> countryLocale(code) }
                .filter { it.country.isNotEmpty() }
                .distinctBy { it.country }
                .sortedBy { it.displayCountry }

            fun fromCountries(countries: List<String>): Region? {
                val codes = countries.toSet()
                return entries.firstOrNull { region ->
                    val regionCodes = region.slug.split(',').toSet()
                    codes == regionCodes || codes == regionCodes - addedCountryCodes
                }
            }
        }
    }

    enum class StatusGroup(
        val statuses: ImmutableList<MediaStatus>,
        @param:StringRes val displayStringRes: Int,
    ) {
        Released(
            persistentListOf(MediaStatus.ReturningSeries, MediaStatus.Continuing, MediaStatus.Released),
            R.string.translated_value_status_released,
        ),
        Upcoming(
            persistentListOf(
                MediaStatus.Upcoming,
                MediaStatus.InProduction,
                MediaStatus.Planned,
                MediaStatus.PostProduction,
            ),
            R.string.translated_value_status_upcoming,
        ),
        Ended(persistentListOf(MediaStatus.Ended), R.string.translated_value_status_ended),
        Canceled(persistentListOf(MediaStatus.Canceled), R.string.translated_value_status_canceled),
        Rumored(persistentListOf(MediaStatus.Rumored), R.string.translated_value_status_rumored),
        ;

        companion object {
            fun fromStatuses(statuses: List<MediaStatus>?): StatusGroup? {
                if (statuses.isNullOrEmpty()) return null
                return entries.firstOrNull { it.statuses.toSet() == statuses.toSet() }
            }
        }
    }

    fun parentalRange(category: ParentalGuideCategory): Pair<Int, Int>? {
        return when (category) {
            ParentalGuideCategory.Nudity -> parentalNudity
            ParentalGuideCategory.Violence -> parentalViolence
            ParentalGuideCategory.Profanity -> parentalProfanity
            ParentalGuideCategory.Alcohol -> parentalAlcohol
            ParentalGuideCategory.Frightening -> parentalFrightening
        }
    }

    fun parentalParam(category: ParentalGuideCategory): String? {
        return parentalRange(category)?.let { "${it.first}-${it.second}" }
    }

    fun withParentalRange(
        category: ParentalGuideCategory,
        range: Pair<Int, Int>?,
    ): GlobalFilter {
        return when (category) {
            ParentalGuideCategory.Nudity -> copy(parentalNudity = range)
            ParentalGuideCategory.Violence -> copy(parentalViolence = range)
            ParentalGuideCategory.Profanity -> copy(parentalProfanity = range)
            ParentalGuideCategory.Alcohol -> copy(parentalAlcohol = range)
            ParentalGuideCategory.Frightening -> copy(parentalFrightening = range)
        }
    }

    fun ratingRange(source: RatingSource): Pair<Int, Int>? {
        val range = when (source) {
            RatingSource.Trakt -> rating
            RatingSource.Imdb -> imdbRating
            RatingSource.RottenTomatoes -> rtMeter
            RatingSource.RottenTomatoesAudience -> rtUserMeter
        }
        return range?.takeUnless { it == FULL_RATING_RANGE }
    }

    fun ratingParam(source: RatingSource): String? {
        val range = ratingRange(source) ?: return null
        return when (source) {
            RatingSource.Imdb -> "${range.first / 10f}-${range.second / 10f}"
            RatingSource.Trakt,
            RatingSource.RottenTomatoes,
            RatingSource.RottenTomatoesAudience,
            -> "${range.first}-${range.second}"
        }
    }

    fun withRatingRange(
        source: RatingSource,
        range: Pair<Int, Int>?,
    ): GlobalFilter {
        val value = range?.takeUnless { it == FULL_RATING_RANGE }
        return when (source) {
            RatingSource.Trakt -> copy(rating = value)
            RatingSource.Imdb -> copy(imdbRating = value)
            RatingSource.RottenTomatoes -> copy(rtMeter = value)
            RatingSource.RottenTomatoesAudience -> copy(rtUserMeter = value)
        }
    }

    fun withLinkedRatingRange(range: Pair<Int, Int>?): GlobalFilter {
        return RatingSource.entries.fold(this) { filter, source ->
            filter.withRatingRange(source, range)
        }
    }

    val isRatingLinked: Boolean
        get() = RatingSource.entries.map(::ratingRange).distinct().size == 1

    private val isRatingActive: Boolean
        get() = RatingSource.entries.any { ratingRange(it) != null }

    private val isParentalActive: Boolean
        get() = ParentalGuideCategory.entries.any { parentalRange(it) != null }

    val genresParam: String?
        get() = toExclusionParam(includedGenres, allExcludedGenres) { it.slug }

    val watchnowParam: String?
        get() = (availability.orEmpty().map { it.slug } + streamingServices.orEmpty())
            .takeIf { it.isNotEmpty() }
            ?.joinToString(",")

    val certificationsParam: String?
        get() = toExclusionParam(certification, excludedCertifications) { it.slug }

    val countriesParam: String?
        get() = toExclusionParam(countries, excludedCountries) { it } ?: region?.slug

    val statusesParam: String?
        get() = toExclusionParam(statuses, excludedStatuses) { it.slug }

    private val isExclusionActive: Boolean
        get() = excludedGenres != null ||
            favoriteGenres?.excluded == true ||
            excludedCertifications != null ||
            excludedCountries != null ||
            excludedStatuses != null

    val isActive: Boolean
        get() = genre != null ||
            favoriteGenres != null ||
            subgenre != null ||
            years != null ||
            runtime != null ||
            availability != null ||
            streamingServices != null ||
            certification != null ||
            region != null ||
            countries != null ||
            statuses != null ||
            isExclusionActive ||
            isRatingActive ||
            isParentalActive ||
            hideWatched ||
            hideWatchlist

    val isAdvancedActive: Boolean
        get() = genre != null ||
            favoriteGenres != null ||
            subgenre != null ||
            years != null ||
            runtime != null ||
            availability != null ||
            streamingServices != null ||
            certification != null ||
            region != null ||
            countries != null ||
            statuses != null ||
            isExclusionActive ||
            isRatingActive ||
            isParentalActive
}

const val EXCLUSION_PREFIX = "-"

private val FULL_RATING_RANGE = 0 to 100

private fun mergeGenres(
    genres: List<MediaGenre>?,
    favorites: GlobalFilter.FavoriteGenres?,
): List<MediaGenre>? {
    return (genres.orEmpty() + favorites?.genres.orEmpty())
        .distinct()
        .takeIf { it.isNotEmpty() }
}

internal fun <T> toExclusionTokens(
    included: List<T>?,
    excluded: List<T>?,
    slug: (T) -> String,
): List<String> {
    val includedTokens = included.orEmpty().flatMap { slug(it).split(',') }
    val excludedTokens = excluded.orEmpty().flatMap { item ->
        slug(item).split(',').map { "$EXCLUSION_PREFIX$it" }
    }

    return (includedTokens + excludedTokens).distinct()
}

private fun <T> toExclusionParam(
    included: List<T>?,
    excluded: List<T>?,
    slug: (T) -> String,
): String? {
    return toExclusionTokens(included, excluded, slug)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(",")
}
