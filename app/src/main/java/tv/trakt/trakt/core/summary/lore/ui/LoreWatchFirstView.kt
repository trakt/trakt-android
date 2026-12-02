package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage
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
import tv.trakt.trakt.ui.theme.TraktTheme

private val CardShape = RoundedCornerShape(16.dp)
private val PosterWidth = 32.dp
private val PosterHeight = 48.dp
private val ProgressBarHeight = 6.dp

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
    val isCaughtUp = mustWatchTotal > 0 && toGoCount == 0 && !loading

    Column(
        verticalArrangement = spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(TraktTheme.colors.panelCardContainer)
            .padding(14.dp),
    ) {
        Row(
            horizontalArrangement = spacedBy(8.dp),
            verticalAlignment = CenterVertically,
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
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                modifier = Modifier.weight(1F, fill = false),
            )

            when {
                loading -> Unit
                isCaughtUp -> LoreBadge(text = stringResource(R.string.text_movie_lore_caught_up))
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
                    text = counts.joinToString(" · "),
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

@Composable
private fun LoreProgressBar(
    mustWatch: List<LoreItem>,
    optional: List<LoreItem>,
    loading: Boolean,
) {
    Row(
        horizontalArrangement = spacedBy(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(ProgressBarHeight),
    ) {
        mustWatch.forEach { item ->
            LoreProgressStep(seen = item.seen && !loading, optional = false)
        }
        if (mustWatch.isNotEmpty() && optional.isNotEmpty()) {
            Box(modifier = Modifier.width(6.dp))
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
private fun LoreBadge(text: String) {
    Text(
        text = text,
        color = TraktTheme.colors.textPrimary,
        style = TraktTheme.typography.meta,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(100))
            .background(TraktTheme.colors.chipContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
internal fun LoreWatchFirstView(
    watchFirst: MediaLore.WatchFirst,
    progress: LoreProgress,
    signedIn: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    val mustWatch = progress.mustWatch
    val optional = progress.optional
    val hasShows = (mustWatch + optional).any { it.title.type == MediaType.Show }
    val hasMustWatch = watchFirst.verdict != MediaLore.Verdict.NotNeeded && mustWatch.isNotEmpty()

    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        LoreSectionHeader(
            text = stringResource(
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
                .clip(CardShape)
                .background(TraktTheme.colors.panelCardContainer)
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
                Column(verticalArrangement = spacedBy(10.dp)) {
                    mustWatch.forEach { item ->
                        LoreTitleRow(
                            title = item.title,
                            seen = signedIn && !loading && item.seen,
                        )
                    }
                }
            }

            LoreMarkdown(
                text = watchFirst.note,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmall.copy(lineHeight = 1.4.em),
            )

            if (optional.isNotEmpty()) {
                LoreOptionalTitles(
                    items = optional,
                    hasShows = optional.any { it.title.type == MediaType.Show },
                    seenVisible = signedIn && !loading,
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
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = spacedBy(10.dp)) {
        Row(
            horizontalArrangement = spacedBy(4.dp),
            verticalAlignment = CenterVertically,
            modifier = Modifier.onClick { expanded = !expanded },
        ) {
            Text(
                text = optionalTitlesLabel(count = items.size, hasShows = hasShows),
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down_small),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (expanded) 180F else 0F),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = spacedBy(10.dp)) {
                items.forEach { item ->
                    LoreTitleRow(
                        title = item.title,
                        seen = seenVisible && item.seen,
                    )
                }
            }
        }
    }
}

@Composable
internal fun LoreTitleRow(
    title: LoreTitle,
    seen: Boolean,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        horizontalArrangement = spacedBy(12.dp),
        verticalAlignment = CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        LorePoster(url = title.posterUrl)

        Column(
            verticalArrangement = spacedBy(2.dp),
            modifier = Modifier.weight(1F),
        ) {
            Text(
                text = title.title,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            title.year?.let {
                Text(
                    text = it.toString(),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.meta,
                )
            }
        }

        trailing?.invoke()

        if (seen) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = TraktTheme.colors.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
internal fun LorePoster(
    url: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = PosterWidth, height = PosterHeight)
            .clip(RoundedCornerShape(6.dp))
            .background(TraktTheme.colors.placeholderContainer),
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun WatchFirstPreview() {
    TraktThemePreview {
        val watchFirst = requireNotNull(PreviewLore.watchFirst)
        LoreWatchFirstView(
            watchFirst = watchFirst,
            progress = LoreProgress.from(PreviewLore, LoreWatched.None),
            signedIn = true,
            loading = false,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun ProgressPreview() {
    TraktThemePreview {
        LoreProgressView(
            progress = LoreProgress.from(PreviewLore, LoreWatched.None),
            mediaTitle = "Dune: Part Two",
            signedIn = true,
            loading = false,
        )
    }
}
