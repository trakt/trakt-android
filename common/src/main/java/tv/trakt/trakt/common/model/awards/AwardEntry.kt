package tv.trakt.trakt.common.model.awards

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.Images.Size.Thumb
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.common.networking.AwardDto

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
) {
    companion object {
        private val CategoryPrefix = Regex("^.*?\\bAwards? for ")

        fun fromDto(dto: AwardDto): AwardEntry {
            val category = dto.award.name.replace(CategoryPrefix, "")
            return AwardEntry(
                ceremonySlug = dto.ceremony.slug,
                ceremonyName = dto.ceremony.name,
                ceremony = AwardCeremonyKey.fromSlug(dto.ceremony.slug),
                edition = dto.ceremony.edition,
                category = category.ifEmpty { dto.award.name },
                year = dto.year,
                won = dto.won,
                personSlug = dto.person?.ids?.slug?.let { SlugId(it) },
                personName = dto.person?.name,
                personImageUrl = dto.person?.ids?.trakt?.let {
                    Images.forPerson(it.toTraktId()).getHeadshotUrl(Thumb)
                },
            )
        }
    }
}
