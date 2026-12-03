package tv.trakt.trakt.core.summary.lore.ui

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableSet
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.core.summary.lore.model.LoreWatched

internal val PreviewFilmPart1 = PreviewLoreTitles[0]
internal val PreviewShowProphecy = PreviewLoreTitles[1]
internal val PreviewFilmClassic = LoreTitle(
    id = TraktId(3),
    slug = SlugId("dune-1984"),
    type = MediaType.Movie,
    title = "Dune",
    year = 1984,
    posterUrl = null,
)

internal val PreviewVipUser = PreviewData.user1.copy(isVip = true)

internal fun previewWatched(vararg titles: LoreTitle): LoreWatched {
    val (shows, movies) = titles.partition { it.type == MediaType.Show }
    return LoreWatched(
        movieIds = movies.map { it.id }.toImmutableSet(),
        showIds = shows.map { it.id }.toImmutableSet(),
    )
}

internal val PreviewLoreWithShow = PreviewLore.copy(
    kind = MediaLore.Kind.RichWorld,
    watchFirst = requireNotNull(PreviewLore.watchFirst).copy(
        movies = persistentListOf(PreviewFilmPart1),
        shows = persistentListOf(PreviewShowProphecy),
    ),
    earlier = persistentListOf(PreviewFilmClassic, PreviewFilmPart1),
)

internal val PreviewLoreNotNeeded = PreviewLore.copy(
    kind = MediaLore.Kind.Standalone,
    watchFirst = requireNotNull(PreviewLore.watchFirst).copy(
        verdict = MediaLore.Verdict.NotNeeded,
        note = "Each story stands on its own.",
        movies = persistentListOf(),
    ),
)

internal val PreviewLoreWithoutWatchFirst = PreviewLore.copy(
    kind = MediaLore.Kind.Adaptation,
    watchFirst = null,
    attribution = null,
)

internal val PreviewLoreHelpful = PreviewLore.copy(
    watchFirst = requireNotNull(PreviewLore.watchFirst).copy(
        verdict = MediaLore.Verdict.Helpful,
        note = "A quick refresher on the first film makes the sequel easier to follow.",
    ),
)

internal val PreviewLoreMultipleMustWatch = PreviewLore.copy(
    earlier = persistentListOf(PreviewFilmClassic, PreviewFilmPart1),
    watchFirst = requireNotNull(PreviewLore.watchFirst).copy(
        movies = persistentListOf(PreviewFilmClassic, PreviewFilmPart1),
    ),
)

internal val PreviewLoreOptionalOnly = PreviewLore.copy(
    earlier = persistentListOf(PreviewFilmClassic, PreviewFilmPart1),
    watchFirst = requireNotNull(PreviewLore.watchFirst).copy(
        verdict = MediaLore.Verdict.Helpful,
        note = "None of the earlier titles are required.",
        movies = persistentListOf(),
    ),
)
