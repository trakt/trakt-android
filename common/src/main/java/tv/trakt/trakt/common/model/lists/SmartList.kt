package tv.trakt.trakt.common.model.lists

import android.content.res.Resources
import android.icu.text.NumberFormat
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import org.openapitools.client.models.GetUsersListsListSmartListDraft200ResponseFilters.GenresOperator
import org.openapitools.client.models.GetUsersListsListSmartListDraft200ResponseFilters.KeywordsOperator
import org.openapitools.client.models.GetUsersListsListSmartListDraft200ResponseFilters.PeopleOperator
import tv.trakt.trakt.common.helpers.extensions.capitalize
import tv.trakt.trakt.common.helpers.extensions.thousandsFormat
import tv.trakt.trakt.common.helpers.extensions.toZonedDateTime
import tv.trakt.trakt.common.helpers.serializers.ImmutableListSerializer
import tv.trakt.trakt.common.helpers.serializers.ZonedDateTimeSerializer
import tv.trakt.trakt.common.model.Ids
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.globalfilter.EXCLUSION_PREFIX
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.RatingSource
import tv.trakt.trakt.common.model.globalfilter.toExclusionTokens
import tv.trakt.trakt.common.networking.SmartListDto
import tv.trakt.trakt.common.networking.SmartListFiltersDto
import tv.trakt.trakt.resources.R
import java.time.ZonedDateTime
import java.util.Locale

const val SMART_LIST_OPEN_VOTES_CEILING = 999_999_999

internal fun appLocale(): Locale {
    return AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
}

@Immutable
@Serializable
data class SmartList(
    val ids: Ids,
    val name: String,
    val privacy: CustomList.Privacy?,
    @Serializable(ZonedDateTimeSerializer::class)
    val createdAt: ZonedDateTime,
    @Serializable(ZonedDateTimeSerializer::class)
    val updatedAt: ZonedDateTime,
    val images: Images?,
    val filters: SmartListFilters,
) {
    @Composable
    fun rememberDescription(): String {
        val resources = LocalResources.current
        val configuration = LocalConfiguration.current

        return remember(this, configuration) {
            toSummaryLabels(resources, appLocale()).joinToString(", ")
        }
    }

    @Composable
    fun rememberRecipePreview(): SmartListRecipePreview {
        val resources = LocalResources.current
        val configuration = LocalConfiguration.current

        return remember(this, configuration) {
            SmartListRecipePreview.fromLabels(toSummaryLabels(resources, appLocale()))
        }
    }

    @Composable
    fun rememberRecipe(awardCeremonies: List<AwardCeremony>): SmartListRecipe {
        val resources = LocalResources.current
        val configuration = LocalConfiguration.current

        return remember(this, awardCeremonies, configuration) {
            SmartListRecipe.from(
                filters = filters,
                awardCeremonies = awardCeremonies,
                resources = resources,
                locale = appLocale(),
            )
        }
    }

    private fun toSummaryLabels(
        resources: Resources,
        locale: Locale,
    ): List<String> {
        return listOf(resources.getString(filters.source.displayRes)) +
            filters.toSummaryParts(resources, locale)
    }

    companion object {
        fun fromDto(dto: SmartListDto): SmartList {
            return SmartList(
                ids = Ids(
                    trakt = TraktId(dto.ids.trakt),
                    slug = SlugId(dto.ids.slug),
                ),
                name = dto.name,
                privacy = CustomList.Privacy.fromString(dto.privacy),
                createdAt = dto.createdAt.toZonedDateTime(),
                updatedAt = dto.updatedAt.toZonedDateTime(),
                images = Images(
                    posters = dto.images.posters
                        .distinct()
                        .toImmutableList(),
                ),
                filters = SmartListFilters.fromDto(dto),
            )
        }
    }
}

enum class SmartListSource(
    val value: String,
    @StringRes val displayRes: Int,
) {
    Trending("trending", R.string.list_title_trending),
    Popular("popular", R.string.list_title_most_popular),
    Anticipated("anticipated", R.string.list_title_most_anticipated),
    Recommendations("recommendations", R.string.list_title_recommended),
    Watchlist("watchlist", R.string.list_title_watchlist),
    Library("library", R.string.list_title_library),
    Discover("discover", R.string.list_title_all_titles),
    Unknown("", R.string.text_unknown),
    ;

    companion object {
        fun fromApiValue(value: String): SmartListSource {
            return entries
                .firstOrNull { it.value == value }
                ?: Unknown
        }

        fun fromDiscoverSection(section: DiscoverSection): SmartListSource {
            return when (section) {
                DiscoverSection.Trending -> Trending
                DiscoverSection.Popular -> Popular
                DiscoverSection.Anticipated -> Anticipated
                DiscoverSection.Recommended -> Recommendations
            }
        }
    }
}

@Immutable
@Serializable
data class SmartListFilters(
    val media: MediaMode,
    val source: SmartListSource,
    @Serializable(with = ImmutableListSerializer::class)
    val genres: ImmutableList<MediaGenre>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val excludedGenres: ImmutableList<MediaGenre>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val subgenres: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val certifications: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val excludedCertifications: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val languages: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val countries: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val excludedCountries: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val statuses: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val networks: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val availability: ImmutableList<GlobalFilter.Availability>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val streamingServices: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val years: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val ratings: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val runtimes: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val imdbRatings: ImmutableList<Float>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val rtMeters: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val rtUserMeters: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val parentalNudity: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val parentalViolence: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val parentalProfanity: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val parentalAlcohol: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val parentalFrightening: ImmutableList<Int>? = null,
    val parentalIncludeUnrated: Boolean = false,
    val watchnowCountry: String? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val keywords: ImmutableList<String>? = null,
    val keywordsMatchAll: Boolean = false,
    @Serializable(with = ImmutableListSerializer::class)
    val people: ImmutableList<String>? = null,
    val peopleMatchAll: Boolean = false,
    val peopleRole: SmartListPeopleRole? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val studios: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val awards: ImmutableList<String>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val awardYears: ImmutableList<Int>? = null,
    val awardWon: Boolean = false,
    val genresMatchAll: Boolean = false,
    val releasedWithinDays: Int? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val votes: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val imdbVotes: ImmutableList<Int>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val tmdbRatings: ImmutableList<Float>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val letterboxdRatings: ImmutableList<Float>? = null,
    @Serializable(with = ImmutableListSerializer::class)
    val malRatings: ImmutableList<Float>? = null,
    val ignoreWatched: Boolean = false,
    val ignoreWatchlisted: Boolean = false,
    val ignoreWatching: Boolean = false,
    val ignoreUnreleased: Boolean = false,
    val ignoreReleased: Boolean = false,
    val ignoreEnded: Boolean = false,
    val ignoreAiring: Boolean = false,
    val ignoreNoReleaseDate: Boolean = false,
) {
    val genreTokens: List<String>
        get() = toExclusionTokens(genres, excludedGenres) { it.slug }

    val certificationTokens: List<String>
        get() = toExclusionTokens(certifications, excludedCertifications) { it }

    val countryTokens: List<String>
        get() = toExclusionTokens(countries, excludedCountries) { it }

    val watchnowTokens: List<String>
        get() = availability.orEmpty().map { it.slug } + streamingServices.orEmpty()

    fun toSummaryParts(
        resources: Resources,
        locale: Locale,
    ): List<String> {
        fun excluded(label: String) = resources.getString(R.string.option_text_excluded, label)

        val values = genres.orEmpty().map { resources.getString(it.displayStringRes) } +
            excludedGenres.orEmpty().map { excluded(resources.getString(it.displayStringRes)) } +
            subgenres.orEmpty().map { it.toGenreLabel(resources) } +
            certifications.orEmpty().map { it.uppercase(locale) } +
            excludedCertifications.orEmpty().map { excluded(it.uppercase(locale)) } +
            languages.orEmpty().map { Locale.forLanguageTag(it).getDisplayLanguage(locale) } +
            countries.orEmpty().map { it.uppercase(locale) } +
            excludedCountries.orEmpty().map { excluded(it.uppercase(locale)) } +
            statuses.orEmpty().map { it.toSummaryTitleCase() } +
            networks.orEmpty().map { it.toSearchableLabel(::excluded) } +
            keywords.orEmpty().map { it.toSearchableLabel(::excluded) } +
            people.orEmpty().map { it.toSearchableLabel(::excluded) } +
            studios.orEmpty().map { it.toSearchableLabel(::excluded) } +
            availability.orEmpty().map { resources.getString(it.displayStringRes) } +
            streamingServices.orEmpty().map { it.toSummaryTitleCase() } +
            awards.orEmpty().map { it.toSummaryTitleCase() }

        val ranges = listOfNotNull(
            formatNumberRange(years.orEmpty(), R.string.advanced_filter_label_release_year, resources),
            formatPercentRange(ratings.orEmpty(), "Trakt", resources, locale),
            formatNumberRange(runtimes.orEmpty(), R.string.advanced_filter_label_runtime, resources),
            formatFloatRange(imdbRatings.orEmpty(), resources)?.let { "IMDb $it" },
            formatPercentRange(rtMeters.orEmpty(), "RT", resources, locale),
            formatPercentRange(rtUserMeters.orEmpty(), "RT Audience", resources, locale),
            formatFloatRange(tmdbRatings.orEmpty(), resources)?.let { "TMDB $it" },
            formatFloatRange(letterboxdRatings.orEmpty(), resources)?.let { "Letterboxd $it" },
            formatFloatRange(malRatings.orEmpty(), resources)?.let { "MAL $it" },
            formatVotesRange(votes.orEmpty(), "Trakt", resources, locale),
            formatVotesRange(imdbVotes.orEmpty(), "IMDb", resources, locale),
            releasedWithinDays?.let {
                resources.getString(R.string.list_summary_released_within_days, it.toString())
            },
            formatPlainRange(awardYears.orEmpty(), resources)?.let {
                resources.getString(
                    R.string.text_smart_list_recipe_detail,
                    resources.getString(R.string.label_smart_list_ceremony_year),
                    it,
                )
            },
        ) + ParentalGuideCategory.entries.mapNotNull { category ->
            formatParentalRange(category, parentalRange(category).orEmpty(), resources)
        }

        val flags = listOfNotNull(
            resources.getString(R.string.toggle_text_award_winners_only).takeIf { awardWon },
            resources.getString(R.string.toggle_text_include_unrated_parental).takeIf { parentalIncludeUnrated },
            resources.getString(R.string.header_hide_watched).takeIf { ignoreWatched },
            resources.getString(R.string.header_hide_watchlisted).takeIf { ignoreWatchlisted },
        )

        return values + ranges + flags
    }

    val hasMoreFilters: Boolean
        get() = moreFiltersCount > 0

    val hasAwardFilters: Boolean
        get() = awardFiltersCount > 0

    val hasParentalFilters: Boolean
        get() = ParentalGuideCategory.entries.any { parentalRange(it) != null }

    val awardFiltersCount: Int
        get() = listOf(
            !awards.isNullOrEmpty(),
            !awardYears.isNullOrEmpty(),
            awardWon,
        ).count { it }

    val moreFiltersCount: Int
        get() = listOf(
            !keywords.isNullOrEmpty(),
            !people.isNullOrEmpty(),
            peopleRole != null,
            !studios.isNullOrEmpty(),
            !networks.isNullOrEmpty(),
            !languages.isNullOrEmpty(),
            watchnowCountry != null,
            releasedWithinDays != null,
            !votes.isNullOrEmpty(),
            !imdbVotes.isNullOrEmpty(),
            !tmdbRatings.isNullOrEmpty(),
            !letterboxdRatings.isNullOrEmpty(),
            !malRatings.isNullOrEmpty(),
            parentalIncludeUnrated,
            ignoreWatching,
            ignoreUnreleased,
            ignoreReleased,
            ignoreEnded,
            ignoreAiring,
            ignoreNoReleaseDate,
        ).count { it }

    fun withoutShowOnlyFilters(): SmartListFilters {
        if (media != MediaMode.Movies) return this

        return copy(
            networks = null,
            ignoreWatching = false,
            ignoreEnded = false,
            ignoreAiring = false,
        )
    }

    fun withAwards(values: List<String>): SmartListFilters {
        if (values.isEmpty()) return copy(awards = null, awardYears = null, awardWon = false)
        return copy(awards = values.toImmutableList())
    }

    /** Drops awards whose ceremony does not cover the list's media type. */
    fun withAwardsFor(catalog: List<AwardCeremony>): SmartListFilters {
        val current = awards ?: return this
        val fitting = current.filter { raw ->
            val slug = raw.removePrefix(EXCLUSION_PREFIX)
            val ceremony = catalog.firstOrNull { ceremony -> ceremony.awards.any { it.slug == slug } }
            ceremony == null || ceremony.supports(media)
        }
        return withAwards(fitting)
    }

    fun parentalRange(category: ParentalGuideCategory): ImmutableList<Int>? {
        return when (category) {
            ParentalGuideCategory.Nudity -> parentalNudity
            ParentalGuideCategory.Violence -> parentalViolence
            ParentalGuideCategory.Profanity -> parentalProfanity
            ParentalGuideCategory.Alcohol -> parentalAlcohol
            ParentalGuideCategory.Frightening -> parentalFrightening
        }
    }

    fun withParentalRange(
        category: ParentalGuideCategory,
        range: ImmutableList<Int>?,
    ): SmartListFilters {
        return when (category) {
            ParentalGuideCategory.Nudity -> copy(parentalNudity = range)
            ParentalGuideCategory.Violence -> copy(parentalViolence = range)
            ParentalGuideCategory.Profanity -> copy(parentalProfanity = range)
            ParentalGuideCategory.Alcohol -> copy(parentalAlcohol = range)
            ParentalGuideCategory.Frightening -> copy(parentalFrightening = range)
        }
    }

    fun cleared(): SmartListFilters =
        SmartListFilters(
            media = media,
            source = source,
        )

    companion object {
        val Default = SmartListFilters(
            media = MediaMode.Media,
            source = SmartListSource.Trending,
        )

        fun fromDto(dto: SmartListDto): SmartListFilters {
            return fromDto(
                source = dto.source,
                mediaType = dto.mediaType,
                filters = dto.filters,
            )
        }

        fun fromDto(
            source: String,
            mediaType: String,
            filters: SmartListFiltersDto,
        ): SmartListFilters {
            return SmartListFilters(
                source = SmartListSource.fromApiValue(source),
                media = when (mediaType) {
                    "movies" -> MediaMode.Movies
                    "media" -> MediaMode.Media
                    else -> MediaMode.Shows
                },
                genres = filters.genres.included()
                    .mapNotNull { MediaGenre.fromSlug(it) }
                    .toImmutableList(),
                excludedGenres = filters.genres.excluded()
                    .mapNotNull { MediaGenre.fromSlug(it) }
                    .toImmutableList(),
                subgenres = filters.subgenres.orEmpty().distinct().toImmutableList(),
                certifications = filters.certifications.included().toImmutableList(),
                excludedCertifications = filters.certifications.excluded().toImmutableList(),
                languages = filters.languages.orEmpty().distinct().toImmutableList(),
                countries = filters.countries.included().toImmutableList(),
                excludedCountries = filters.countries.excluded().toImmutableList(),
                statuses = filters.statuses.orEmpty().distinct().toImmutableList(),
                networks = filters.networks.orEmpty().distinct().toImmutableList(),
                availability = filters.watchnow.orEmpty()
                    .distinct()
                    .mapNotNull { GlobalFilter.Availability.fromSlug(it) }
                    .toImmutableList(),
                streamingServices = filters.watchnow.orEmpty()
                    .distinct()
                    .filter { GlobalFilter.Availability.fromSlug(it) == null }
                    .toImmutableList(),
                years = filters.years.orEmpty().toImmutableList(),
                ratings = filters.ratings.orEmpty().toImmutableList(),
                runtimes = filters.runtimes.orEmpty().toImmutableList(),
                imdbRatings = filters.imdbRatings.orEmpty().toImmutableList(),
                rtMeters = filters.rtMeters.orEmpty().toImmutableList(),
                rtUserMeters = filters.rtUserMeters.orEmpty().toImmutableList(),
                parentalNudity = filters.parentalNudity?.toImmutableList(),
                parentalViolence = filters.parentalViolence?.toImmutableList(),
                parentalProfanity = filters.parentalProfanity?.toImmutableList(),
                parentalAlcohol = filters.parentalAlcohol?.toImmutableList(),
                parentalFrightening = filters.parentalFrightening?.toImmutableList(),
                parentalIncludeUnrated = filters.parentalIncludeUnrated ?: false,
                watchnowCountry = filters.watchnowCountry,
                keywords = filters.keywords?.distinct()?.toImmutableList(),
                keywordsMatchAll = filters.keywordsOperator == KeywordsOperator.AND,
                people = filters.people?.distinct()?.toImmutableList(),
                peopleMatchAll = filters.peopleOperator == PeopleOperator.AND,
                peopleRole = SmartListPeopleRole.fromValue(filters.peopleRole?.value),
                studios = filters.studios?.distinct()?.toImmutableList(),
                awards = filters.awards?.distinct()?.toImmutableList(),
                awardYears = filters.awardYears?.toImmutableList(),
                awardWon = filters.awardWon ?: false,
                genresMatchAll = filters.genresOperator == GenresOperator.AND,
                releasedWithinDays = filters.releasedWithinDays,
                votes = filters.votes?.toImmutableList(),
                imdbVotes = filters.imdbVotes?.toImmutableList(),
                tmdbRatings = filters.tmdbRatings?.toImmutableList(),
                letterboxdRatings = filters.letterboxdRatings?.toImmutableList(),
                malRatings = filters.malRatings?.toImmutableList(),
                ignoreWatched = filters.ignoreWatched ?: false,
                ignoreWatchlisted = filters.ignoreWatchlisted ?: false,
                ignoreWatching = filters.ignoreWatching ?: false,
                ignoreUnreleased = filters.ignoreUnreleased ?: false,
                ignoreReleased = filters.ignoreReleased ?: false,
                ignoreEnded = filters.ignoreEnded ?: false,
                ignoreAiring = filters.ignoreAiring ?: false,
                ignoreNoReleaseDate = filters.ignoreNoReleaseDate ?: false,
            )
        }

        fun fromGlobalFilter(
            filter: GlobalFilter,
            source: SmartListSource,
        ): SmartListFilters {
            return SmartListFilters(
                media = filter.mode,
                source = source,
                genres = filter.includedGenres?.toImmutableList(),
                excludedGenres = filter.allExcludedGenres?.toImmutableList(),
                subgenres = filter.subgenre,
                certifications = filter.certification?.map { it.slug }?.toImmutableList(),
                excludedCertifications = filter.excludedCertifications?.map { it.slug }?.toImmutableList(),
                countries = filter.countries ?: filter.region?.slug?.split(',')?.toImmutableList(),
                excludedCountries = filter.excludedCountries,
                statuses = filter.statusesParam?.split(',')?.toImmutableList(),
                availability = filter.availability,
                streamingServices = filter.streamingServices,
                years = filter.years?.toRange(),
                ratings = filter.ratingRange(RatingSource.Trakt)?.toRange(),
                imdbRatings = filter.ratingRange(RatingSource.Imdb)
                    ?.let { persistentListOf(it.first / 10f, it.second / 10f) },
                rtMeters = filter.ratingRange(RatingSource.RottenTomatoes)?.toRange(),
                rtUserMeters = filter.ratingRange(RatingSource.RottenTomatoesAudience)?.toRange(),
                runtimes = filter.runtime?.toRange(),
                parentalNudity = filter.parentalNudity?.toRange(),
                parentalViolence = filter.parentalViolence?.toRange(),
                parentalProfanity = filter.parentalProfanity?.toRange(),
                parentalAlcohol = filter.parentalAlcohol?.toRange(),
                parentalFrightening = filter.parentalFrightening?.toRange(),
                ignoreWatched = filter.hideWatched,
                ignoreWatchlisted = filter.hideWatchlist,
            )
        }
    }
}

private fun List<String>?.included(): List<String> =
    orEmpty()
        .filterNot { it.startsWith(EXCLUSION_PREFIX) }
        .distinct()

private fun List<String>?.excluded(): List<String> =
    orEmpty()
        .filter { it.startsWith(EXCLUSION_PREFIX) }
        .map { it.removePrefix(EXCLUSION_PREFIX) }
        .distinct()

private fun Pair<Int, Int>.toRange(): ImmutableList<Int> = persistentListOf(first, second)

internal fun formatParentalRange(
    category: ParentalGuideCategory,
    range: List<Int>,
    resources: Resources,
): String? {
    val min = range.getOrNull(0) ?: return null
    val max = range.getOrNull(1) ?: ParentalGuideSeverity.Max

    return resources.getString(
        R.string.advanced_filter_label_parental_guide,
        resources.getString(category.displayRes),
        resources.getString(ParentalGuideSeverity.fromValue(min).displayRes),
        resources.getString(ParentalGuideSeverity.fromValue(max).displayRes),
    )
}

internal fun formatNumberRange(
    range: List<Int>,
    @StringRes labelRes: Int,
    resources: Resources,
): String? {
    val min = range.getOrNull(0)
    val max = range.getOrNull(1)

    return when {
        min != null && max != null -> resources.getString(labelRes, min, max)
        min != null -> resources.getString(R.string.list_summary_range_from, min.toString())
        else -> null
    }
}

internal fun formatPlainRange(
    range: List<Int>,
    resources: Resources,
): String? {
    val min = range.getOrNull(0) ?: return null
    val max = range.getOrNull(1)
        ?: return resources.getString(R.string.list_summary_range_from, min.toString())

    return resources.getString(R.string.list_summary_range_between, min.toString(), max.toString())
}

internal fun formatFloatRange(
    range: List<Float>,
    resources: Resources,
): String? {
    val min = range.getOrNull(0)
    val max = range.getOrNull(1)

    return when {
        min != null && max != null -> {
            resources.getString(
                R.string.list_summary_range_between,
                min.toString(),
                max.toString(),
            )
        }
        min != null -> {
            resources.getString(R.string.list_summary_range_from, min.toString())
        }
        else -> {
            null
        }
    }
}

internal fun formatVotesRange(
    range: List<Int>,
    source: String,
    resources: Resources,
    locale: Locale,
): String? {
    val min = range.getOrNull(0) ?: return null
    val max = range.getOrNull(1)

    return when {
        max == null || max >= SMART_LIST_OPEN_VOTES_CEILING -> {
            resources.getString(
                R.string.list_summary_votes_from,
                min.thousandsFormat(locale, significantDigits = 2),
                source,
            )
        }
        else -> {
            resources.getString(
                R.string.list_summary_votes_between,
                min.thousandsFormat(locale, significantDigits = 2),
                max.thousandsFormat(locale, significantDigits = 2),
                source,
            )
        }
    }
}

internal fun formatPercentRange(
    range: List<Int>,
    label: String,
    resources: Resources,
    locale: Locale,
): String? {
    val min = range.getOrNull(0)
    val max = range.getOrNull(1)
    val percentFormat = NumberFormat.getPercentInstance(locale)

    return when {
        min != null && max != null -> {
            resources.getString(
                R.string.list_summary_range_labeled_between,
                label,
                percentFormat.format(min / 100.0),
                percentFormat.format(max / 100.0),
            )
        }
        min != null -> {
            resources.getString(
                R.string.list_summary_range_labeled_from,
                label,
                percentFormat.format(min / 100.0),
            )
        }
        else -> {
            null
        }
    }
}

private fun String.toSearchableLabel(excluded: (String) -> String): String {
    if (!startsWith(EXCLUSION_PREFIX)) return toSummaryTitleCase()
    return excluded(removePrefix(EXCLUSION_PREFIX).toSummaryTitleCase())
}

internal fun String.toGenreLabel(resources: Resources): String {
    val genre = MediaGenre.fromSlug(this) ?: return toSummaryTitleCase()
    return resources.getString(genre.displayStringRes)
}

internal fun String.toSummaryTitleCase(): String {
    return split('-', '_').joinToString(" ") { it.capitalize() }
}
