package tv.trakt.trakt.common.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import tv.trakt.trakt.common.data.dto.MediaMatchDto
import tv.trakt.trakt.common.helpers.serializers.ImmutableListSerializer

@Immutable
@Serializable
data class MediaMatch(
    val score: Int?,
    @Serializable(ImmutableListSerializer::class)
    val taste: ImmutableList<Taste> = persistentListOf(),
    val kind: Kind = Kind.Match,
    val reasons: HypeReasons? = null,
) {
    val isLow: Boolean
        get() = score != null && score < LOW_THRESHOLD

    @Serializable
    enum class Kind {
        Match,
        Hype,
    }

    @Immutable
    @Serializable
    data class Taste(
        val slug: String,
        val label: String,
    )

    @Immutable
    @Serializable
    data class HypeReasons(
        val series: Series? = null,
        val listsTop: Int? = null,
    )

    @Immutable
    @Serializable
    data class Series(
        @Serializable(ImmutableListSerializer::class)
        val films: ImmutableList<Film>,
        val usual: Usual,
    )

    @Immutable
    @Serializable
    data class Film(
        val id: TraktId,
        val slug: String,
        val title: String,
        val stars: Int,
    )

    @Serializable
    enum class Usual {
        Above,
        About,
        Below,
    }

    companion object {
        const val LOW_THRESHOLD = 40

        fun fromDto(dto: MediaMatchDto): MediaMatch {
            return MediaMatch(
                score = dto.match?.coerceIn(0, 100),
                taste = dto.taste.orEmpty()
                    .map { Taste(slug = it.slug, label = it.label) }
                    .toImmutableList(),
                kind = if (dto.kind == "hype") Kind.Hype else Kind.Match,
                reasons = dto.reasons?.let(::reasonsFromDto),
            )
        }

        private fun reasonsFromDto(dto: MediaMatchDto.Reasons): HypeReasons {
            val series = dto.series?.let { series ->
                Series(
                    films = series.films
                        .map {
                            Film(
                                id = TraktId(it.ids.trakt),
                                slug = it.ids.slug,
                                title = it.title,
                                stars = it.stars,
                            )
                        }.toImmutableList(),
                    usual = when (series.usual) {
                        "above" -> Usual.Above
                        "below" -> Usual.Below
                        else -> Usual.About
                    },
                )
            }
            return HypeReasons(
                series = series,
                listsTop = dto.lists?.top,
            )
        }
    }
}
