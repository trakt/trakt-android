package tv.trakt.trakt.common.model.awards

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.data.dto.PersonAwardDto
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.Images.Size.Thumb
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.common.networking.AwardCategoryDto
import tv.trakt.trakt.common.networking.AwardDto
import tv.trakt.trakt.common.networking.AwardEventDto

@Immutable
data class AwardEntry(
    val ceremonySlug: String,
    val ceremonyName: String,
    val ceremony: AwardCeremonyKey,
    val edition: Int?,
    val category: String,
    val year: Int,
    val won: Boolean?,
    val personSlug: SlugId?,
    val personName: String?,
    val personImageUrl: String?,
    val media: AwardMedia? = null,
) {
    companion object {
        private val CategoryPrefix = Regex("^.*?\\bAwards? for ")

        fun fromDto(dto: AwardDto): AwardEntry {
            return fromParts(award = dto.award, ceremony = dto.ceremony, year = dto.year, won = dto.won).copy(
                personSlug = dto.person?.ids?.slug?.let { SlugId(it) },
                personName = dto.person?.name,
                personImageUrl = dto.person?.ids?.trakt?.let {
                    Images.forPerson(it.toTraktId()).getHeadshotUrl(Thumb)
                },
            )
        }

        fun fromDto(dto: PersonAwardDto): AwardEntry {
            val movie = dto.movie?.let {
                AwardMedia(MediaType.Movie, it.ids.trakt.toTraktId(), SlugId(it.ids.slug), it.title)
            }
            val show = dto.show?.let {
                AwardMedia(MediaType.Show, it.ids.trakt.toTraktId(), SlugId(it.ids.slug), it.title)
            }
            return fromParts(award = dto.award, ceremony = dto.ceremony, year = dto.year, won = dto.won).copy(
                media =
                    movie ?: show,
            )
        }

        private fun fromParts(
            award: AwardCategoryDto,
            ceremony: AwardEventDto,
            year: Int,
            won: Boolean?,
        ): AwardEntry {
            val category = award.name.replace(CategoryPrefix, "")
            return AwardEntry(
                ceremonySlug = ceremony.slug,
                ceremonyName = ceremony.name,
                ceremony = AwardCeremonyKey.fromSlug(ceremony.slug),
                edition = ceremony.edition,
                category = category.ifEmpty { award.name },
                year = year,
                won = won,
                personSlug = null,
                personName = null,
                personImageUrl = null,
            )
        }
    }
}
