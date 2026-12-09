package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.core.summary.lore.model.LoreItem
import tv.trakt.trakt.core.summary.lore.model.LoreProgress
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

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
                    mustWatchTotal > 0 -> {
                        stringResource(
                            R.string.text_movie_lore_progress_must_watch,
                            seenCount,
                            mustWatchTotal,
                        )
                    }
                    else -> {
                        stringResource(R.string.text_movie_lore_progress_no_must_watch)
                    }
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                modifier = Modifier.weight(1F, fill = false),
            )

            when {
                loading -> {
                    Unit
                }
                isCaughtUp -> {
                    LoreBadge(
                        text = stringResource(R.string.text_movie_lore_caught_up),
                        iconRes = R.drawable.ic_check,
                    )
                }
                mustWatchTotal > 0 -> {
                    LoreBadge(
                        text = stringResource(R.string.text_movie_lore_progress_to_go, toGoCount),
                    )
                }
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
        optional -> TraktTheme.colors.textPrimary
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
