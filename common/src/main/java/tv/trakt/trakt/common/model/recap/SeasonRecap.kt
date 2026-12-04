package tv.trakt.trakt.common.model.recap

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.coil.withFallback
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.networking.api.v3.model.V3RecapLine
import tv.trakt.trakt.common.networking.api.v3.model.V3SeasonRecapResponse
import tv.trakt.trakt.common.networking.api.v3.model.V3ShowRecapStoryResponse

@Immutable
data class SeasonRecap(
    val season: Int,
    val summary: String,
    val keyPoints: ImmutableList<String>,
    val lines: ImmutableList<RecapLine>,
    val attribution: String?,
    val chapters: ImmutableList<Chapter>,
    val hasStory: Boolean,
) {
    @Immutable
    data class Chapter(
        val key: String,
        val title: String,
        val body: String,
    )

    companion object {
        private val ChapterHeading = Regex("^##[ \\t]+(.+)$", RegexOption.MULTILINE)

        fun fromDto(dto: V3SeasonRecapResponse): SeasonRecap {
            return SeasonRecap(
                season = dto.season,
                summary = dto.recap,
                keyPoints = dto.keyPoints.toImmutableList(),
                lines = dto.whereThingsStand.map { RecapLine.fromDto(it) }.toImmutableList(),
                attribution = dto.attribution
                    ?.takeIf { it.isNotBlank() }
                    ?.let { if (it.startsWith("http")) it else "https://$it" },
                chapters = chaptersFrom(dto.expanded),
                hasStory = !dto.storySegment.isNullOrBlank(),
            )
        }

        private fun chaptersFrom(expanded: String?): ImmutableList<Chapter> {
            if (expanded.isNullOrBlank()) return emptyList<Chapter>().toImmutableList()

            val headings = ChapterHeading.findAll(expanded).toList()
            return headings.mapIndexedNotNull { index, heading ->
                val bodyStart = heading.range.last + 1
                val bodyEnd = headings.getOrNull(index + 1)?.range?.first ?: expanded.length
                val body = expanded.substring(bodyStart, bodyEnd).trim()
                if (body.isEmpty()) return@mapIndexedNotNull null
                Chapter(
                    key = "recap-chapter-$index",
                    title = heading.groupValues[1].trim(),
                    body = body,
                )
            }.toImmutableList()
        }
    }
}

@Immutable
data class ShowRecapStory(
    val segments: ImmutableList<Segment>,
    val lines: ImmutableList<RecapLine>,
) {
    @Immutable
    data class Segment(
        val season: Int,
        val text: String,
    )

    companion object {
        fun fromDto(dto: V3ShowRecapStoryResponse): ShowRecapStory {
            return ShowRecapStory(
                segments = dto.segments.map { Segment(season = it.season, text = it.text) }.toImmutableList(),
                lines = dto.latest.whereThingsStand.map { RecapLine.fromDto(it) }.toImmutableList(),
            )
        }
    }
}

@Immutable
data class RecapLine(
    val text: String,
    val people: ImmutableList<Person>,
) {
    @Immutable
    data class Person(
        val id: TraktId,
        val slug: SlugId,
        val name: String,
        val character: String?,
        val headshotUrl: String?,
        val portraitUrl: String?,
    ) {
        val imageUrl: String?
            get() = portraitUrl.withFallback(headshotUrl)
    }

    companion object {
        fun fromDto(dto: V3RecapLine): RecapLine {
            return RecapLine(
                text = dto.text,
                people = dto.people.map {
                    val id = TraktId(it.person.ids.trakt.toInt())
                    Person(
                        id = id,
                        slug = SlugId(it.person.ids.slug),
                        name = it.person.name,
                        character = it.character?.takeIf { character -> character.isNotBlank() },
                        headshotUrl = Images(headshot = it.person.images?.headshot.orEmpty().toImmutableList())
                            .getHeadshotUrl(Images.Size.Thumb),
                        portraitUrl = null,
                    )
                }.toImmutableList(),
            )
        }
    }
}
