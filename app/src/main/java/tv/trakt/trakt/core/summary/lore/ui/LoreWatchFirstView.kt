package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.core.summary.lore.model.LoreItem
import tv.trakt.trakt.core.summary.lore.model.LoreProgress
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private val PosterWidth = 64.dp
private val ProgressBarHeight = 6.dp
private val StackPosterWidth = 28.dp
private val StackPosterCorner = 6.dp
private val StackPosterOverlap = 10.dp
private const val STACK_SIZE = 3

@Composable
internal fun LoreProgressView(
    progress: LoreProgress,
    mediaTitle: String,
    signedIn: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    val mustWatchTotal = progress.mustWatch.size
    val optionalMovies = progress.optionalMovies

    if (!signedIn) {
        Text(
            text = signedOutLabel(
                mustWatchCount = mustWatchTotal,
                optionalCount = optionalMovies.size,
                hasShows = progress.hasMustWatchShows,
            ),
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
            modifier = modifier,
        )
        return
    }

    val seenCount = if (loading) 0 else progress.seenCount
    val toGoCount = mustWatchTotal - seenCount
    val isCaughtUp = mustWatchTotal > 0 && toGoCount == 0

    Column(
        verticalArrangement = spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, DefaultCardShape)
            .background(TraktTheme.colors.panelCardContainer, DefaultCardShape)
            .padding(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = when {
                    mustWatchTotal > 0 -> stringResource(
                        R.string.text_movie_lore_progress_must_watch,
                        seenCount,
                        mustWatchTotal,
                    )
                    else -> stringResource(R.string.text_movie_lore_progress_no_must_watch)
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                modifier = Modifier.weight(1F, fill = false),
            )

            when {
                loading -> Unit
                isCaughtUp -> LoreBadge(
                    text = stringResource(R.string.text_movie_lore_caught_up),
                    iconRes = R.drawable.ic_check,
                )
                mustWatchTotal > 0 -> LoreBadge(
                    text = stringResource(R.string.text_movie_lore_progress_to_go, toGoCount),
                )
            }
        }

        LoreProgressBar(
            mustWatch = progress.mustWatch,
            optional = optionalMovies,
            loading = loading,
        )

        Column(
            verticalArrangement = spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 1.dp),
        ) {
            if (!loading) {
                val counts = listOfNotNull(
                    stringResource(R.string.text_movie_lore_progress_must_watch_count, seenCount, mustWatchTotal)
                        .takeIf { mustWatchTotal > 0 },
                    stringResource(
                        R.string.text_movie_lore_progress_optional_count,
                        optionalMovies.count { it.seen },
                        optionalMovies.size,
                    ).takeIf { optionalMovies.isNotEmpty() },
                )
                if (counts.isNotEmpty()) {
                    Text(
                        text = counts.joinToString("  •  "),
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.meta,
                    )
                }
            }
            if (isCaughtUp) {
                Text(
                    text = stringResource(R.string.text_movie_lore_progress_ready, mediaTitle),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.meta,
                )
            }
        }
    }
}

@Composable
private fun LoreProgressBar(
    mustWatch: List<LoreItem>,
    optional: List<LoreItem>,
    loading: Boolean,
) {
    Row(
        horizontalArrangement = spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(ProgressBarHeight),
    ) {
        mustWatch.forEach { item ->
            LoreProgressStep(seen = item.seen && !loading, optional = false)
        }
        if (mustWatch.isNotEmpty() && optional.isNotEmpty()) {
            Box(modifier = Modifier.width(8.dp))
        }
        optional.forEach { item ->
            LoreProgressStep(seen = item.seen && !loading, optional = true)
        }
    }
}

@Composable
private fun RowScope.LoreProgressStep(
    seen: Boolean,
    optional: Boolean,
) {
    val seenColor = when {
        optional -> TraktTheme.colors.textSecondary
        else -> TraktTheme.colors.accent
    }
    Box(
        modifier = Modifier
            .weight(1F)
            .height(ProgressBarHeight)
            .clip(RoundedCornerShape(100))
            .background(if (seen) seenColor else TraktTheme.colors.chipContainer),
    )
}

@Composable
private fun LoreBadge(
    text: String,
    iconRes: Int? = null,
) {
    Row(
        horizontalArrangement = spacedBy(4.dp),
        verticalAlignment = CenterVertically,
        modifier = Modifier
            .padding(start = 16.dp)
            .clip(RoundedCornerShape(100))
            .background(TraktTheme.colors.chipContainer)
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        iconRes?.let {
            Icon(
                painter = painterResource(it),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimaryOnAccent,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = text,
            color = TraktTheme.colors.textPrimaryOnAccent,
            style = TraktTheme.typography.meta,
            maxLines = 1,
        )
    }
}

@Composable
internal fun LoreWatchFirstView(
    watchFirst: MediaLore.WatchFirst,
    progress: LoreProgress,
    signedIn: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
    onTitleClick: (LoreTitle) -> Unit = {},
) {
    val mustWatch = progress.mustWatch
    val optional = progress.optional
    val hasShows = (mustWatch + optional).any { it.title.type == MediaType.Show }
    val hasMustWatch = watchFirst.verdict != MediaLore.Verdict.NotNeeded && mustWatch.isNotEmpty()

    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        TraktHeader(
            title = stringResource(
                when {
                    hasShows -> R.string.header_movie_lore_need_anything
                    else -> R.string.header_movie_lore_need_films
                },
            ),
        )

        Column(
            verticalArrangement = spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(TraktTheme.colors.panelCardContainer, DefaultCardShape)
                .padding(14.dp),
        ) {
            if (!(loading && hasMustWatch)) {
                Text(
                    text = answerLabel(
                        verdict = watchFirst.verdict,
                        totalCount = mustWatch.size,
                        unseenCount = mustWatch.size - progress.seenCount,
                    ),
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.paragraph.copy(fontWeight = W600),
                )
            }

            if (hasMustWatch) {
                Column(verticalArrangement = spacedBy(14.dp)) {
                    mustWatch.forEach { item ->
                        LoreTitleRow(
                            title = item.title,
                            seen = signedIn && !loading && item.seen,
                            modifier = Modifier.onClick { onTitleClick(item.title) },
                        )
                    }
                }
            }

            LoreMarkdown(
                text = watchFirst.note,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller
                    .copy(lineHeight = 1.4.em),
            )

            if (optional.isNotEmpty()) {
                LoreOptionalTitles(
                    items = optional,
                    hasShows = optional.any { it.title.type == MediaType.Show },
                    seenVisible = signedIn && !loading,
                    onTitleClick = onTitleClick,
                )
            }
        }
    }
}

@Composable
private fun LoreOptionalTitles(
    items: List<LoreItem>,
    hasShows: Boolean,
    seenVisible: Boolean,
    onTitleClick: (LoreTitle) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, DefaultCardShape)
            .background(TraktTheme.colors.commentReplyContainer, DefaultCardShape)
            .padding(12.dp),
    ) {
        Row(
            horizontalArrangement = spacedBy(10.dp),
            verticalAlignment = CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .onClick { expanded = !expanded },
        ) {
            LorePosterStack(
                titles = items.take(STACK_SIZE).map { it.title },
            )
            Text(
                text = optionalTitlesLabel(count = items.size, hasShows = hasShows),
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                modifier = Modifier.weight(1F),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down_small),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(if (expanded) 180F else 0F),
            )
        }

        if (expanded) {
            Column(verticalArrangement = spacedBy(10.dp)) {
                items.forEach { item ->
                    LoreTitleRow(
                        title = item.title,
                        seen = seenVisible && item.seen,
                        modifier = Modifier.onClick { onTitleClick(item.title) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LorePosterStack(titles: List<LoreTitle>) {
    val shape = RoundedCornerShape(StackPosterCorner)
    Row(horizontalArrangement = spacedBy(-StackPosterOverlap)) {
        titles.forEach { title ->
            VerticalMediaCard(
                title = "",
                imageUrl = title.posterUrl,
                width = StackPosterWidth,
                corner = StackPosterCorner,
                more = false,
                enabled = false,
                modifier = Modifier
                    .width(StackPosterWidth)
                    .border(1.5.dp, TraktTheme.colors.commentReplyContainer, shape),
            )
        }
    }
}

@Composable
internal fun LoreTitleRow(
    title: LoreTitle,
    seen: Boolean,
    modifier: Modifier = Modifier,
    tag: @Composable (() -> Unit)? = null,
) {
    Row(
        horizontalArrangement = spacedBy(12.dp),
        verticalAlignment = CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        LorePoster(
            url = title.posterUrl,
            watched = seen,
        )

        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.weight(1F),
        ) {
            tag?.let {
                Box(modifier = Modifier.padding(bottom = 4.dp)) {
                    it()
                }
            }
            Text(
                text = title.title,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.cardTitle.copy(fontSize = 16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            title.year?.let {
                Text(
                    text = it.toString(),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.cardSubtitle.copy(fontSize = 12.sp),
                )
            }
        }
    }
}

@Composable
internal fun LorePoster(
    url: String?,
    watched: Boolean,
    modifier: Modifier = Modifier,
) {
    VerticalMediaCard(
        title = "",
        imageUrl = url,
        width = PosterWidth,
        corner = 10.dp,
        more = false,
        enabled = false,
        watched = watched,
        modifier = modifier.width(PosterWidth),
    )
}

@Composable
private fun WatchFirstPreviewContent(
    lore: MediaLore,
    watched: LoreWatched = LoreWatched.None,
    signedIn: Boolean = true,
    loading: Boolean = false,
) {
    TraktThemePreview {
        LoreWatchFirstView(
            watchFirst = requireNotNull(lore.watchFirst),
            progress = LoreProgress.from(lore, watched),
            signedIn = signedIn,
            loading = loading,
        )
    }
}

@Composable
private fun ProgressPreviewContent(
    lore: MediaLore,
    watched: LoreWatched = LoreWatched.None,
    signedIn: Boolean = true,
    loading: Boolean = false,
) {
    TraktThemePreview {
        LoreProgressView(
            progress = LoreProgress.from(lore, watched),
            mediaTitle = "Dune: Part Two",
            signedIn = signedIn,
            loading = loading,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstPreview() {
    WatchFirstPreviewContent(lore = PreviewLore)
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstPartiallySeenPreview() {
    WatchFirstPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        watched = previewWatched(PreviewFilmClassic),
    )
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstReadyPreview() {
    WatchFirstPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        watched = previewWatched(PreviewFilmClassic, PreviewFilmPart1),
    )
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstHelpfulPreview() {
    WatchFirstPreviewContent(lore = PreviewLoreHelpful)
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstNotNeededPreview() {
    WatchFirstPreviewContent(lore = PreviewLoreNotNeeded)
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstOptionalOnlyPreview() {
    WatchFirstPreviewContent(
        lore = PreviewLoreOptionalOnly,
        watched = previewWatched(PreviewFilmPart1),
    )
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstWithShowPreview() {
    WatchFirstPreviewContent(
        lore = PreviewLoreWithShow,
        watched = previewWatched(PreviewFilmPart1),
    )
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstLoadingPreview() {
    WatchFirstPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        loading = true,
    )
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstSignedOutPreview() {
    WatchFirstPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        signedIn = false,
    )
}

@PreviewTraktLightDark
@Composable
private fun TitleRowPreview() {
    TraktThemePreview {
        Column(verticalArrangement = spacedBy(10.dp)) {
            LoreTitleRow(title = PreviewFilmPart1, seen = true)
            LoreTitleRow(title = PreviewShowProphecy, seen = false)
            LoreTitleRow(title = PreviewFilmClassic.copy(year = null), seen = false)
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun ProgressPreview() {
    ProgressPreviewContent(lore = PreviewLore)
}

@PreviewTraktLightDark
@Composable
private fun ProgressPartiallySeenPreview() {
    ProgressPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        watched = previewWatched(PreviewFilmClassic),
    )
}

@PreviewTraktLightDark
@Composable
private fun ProgressCaughtUpPreview() {
    ProgressPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        watched = previewWatched(PreviewFilmClassic, PreviewFilmPart1),
    )
}

@PreviewTraktLightDark
@Composable
private fun ProgressWithOptionalPreview() {
    ProgressPreviewContent(
        lore = PreviewLoreWithShow,
        watched = previewWatched(PreviewFilmPart1, PreviewShowProphecy),
    )
}

@PreviewTraktLightDark
@Composable
private fun ProgressNoMustWatchPreview() {
    ProgressPreviewContent(lore = PreviewLoreOptionalOnly)
}

@PreviewTraktLightDark
@Composable
private fun ProgressLoadingPreview() {
    ProgressPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        loading = true,
    )
}

@PreviewTraktLightDark
@Composable
private fun ProgressSignedOutPreview() {
    ProgressPreviewContent(
        lore = PreviewLoreMultipleMustWatch,
        signedIn = false,
    )
}
