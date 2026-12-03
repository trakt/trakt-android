package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.common.ui.theme.colors.Green500
import tv.trakt.trakt.common.ui.theme.colors.Purple400
import tv.trakt.trakt.core.summary.lore.model.LoreItem
import tv.trakt.trakt.core.summary.lore.model.LoreProgress
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.ProgressRing
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private val PosterWidth = 48.dp
private val PosterCorner = 8.dp
private val RingSize = 56.dp
private val MoreButtonWidth = 22.dp
private val MoreButtonHeight = 40.dp
private val MoreIconSize = 14.dp
private val StackPosterWidth = 28.dp
private val StackPosterCorner = 8.dp
private val StackPosterOverlap = 12.dp
private const val STACK_SIZE = 3

@Composable
internal fun LoreWatchFirstView(
    watchFirst: MediaLore.WatchFirst,
    progress: LoreProgress,
    signedIn: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
    collection: UserCollectionState = UserCollectionState.Default,
    onTitleClick: (LoreTitle) -> Unit = {},
    onTitleMoreClick: ((LoreTitle) -> Unit)? = null,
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
                .shadow(TraktTheme.colors.shadowDynamicSmall, DefaultCardShape)
                .background(TraktTheme.colors.panelCardContainer, DefaultCardShape)
                .padding(14.dp),
        ) {
            if (!(loading && hasMustWatch)) {
                Row(
                    horizontalArrangement = spacedBy(10.dp),
                    verticalAlignment = CenterVertically,
                ) {
                    if (hasMustWatch && signedIn) {
                        LoreProgressRing(
                            seenCount = progress.seenCount,
                            totalCount = mustWatch.size,
                        )
                    }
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
            }

            if (hasMustWatch) {
                Column(verticalArrangement = spacedBy(14.dp)) {
                    mustWatch.forEach { item ->
                        LoreTitleRow(
                            title = item.title,
                            seen = signedIn && !loading && item.seen,
                            watchlist = collection.isWatchlist(item.title.id, item.title.type),
                            modifier = Modifier.onClick { onTitleClick(item.title) },
                            onMoreClick = onTitleMoreClick?.let { { it(item.title) } },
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
                    collection = collection,
                    onTitleClick = onTitleClick,
                    onTitleMoreClick = onTitleMoreClick,
                )
            }
        }
    }
}

@Composable
private fun LoreProgressRing(
    seenCount: Int,
    totalCount: Int,
) {
    ProgressRing(
        progress = seenCount.toFloat() / totalCount,
        color = when (seenCount) {
            totalCount -> Green500
            else -> Purple400
        },
        size = RingSize,
    ) {
        Text(
            text = "$seenCount/$totalCount",
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.heading6,
        )
    }
}

@Composable
private fun LoreOptionalTitles(
    items: List<LoreItem>,
    hasShows: Boolean,
    seenVisible: Boolean,
    collection: UserCollectionState,
    onTitleClick: (LoreTitle) -> Unit,
    onTitleMoreClick: ((LoreTitle) -> Unit)?,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, DefaultCardShape)
            .background(TraktTheme.colors.commentReplyContainer, DefaultCardShape)
            .padding(
                horizontal = 14.dp,
                vertical = 12.dp,
            ),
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
            Column(verticalArrangement = spacedBy(14.dp)) {
                items.forEach { item ->
                    LoreTitleRow(
                        title = item.title,
                        seen = seenVisible && item.seen,
                        watchlist = collection.isWatchlist(item.title.id, item.title.type),
                        modifier = Modifier.onClick { onTitleClick(item.title) },
                        onMoreClick = onTitleMoreClick?.let { { it(item.title) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun LorePosterStack(titles: List<LoreTitle>) {
    Row(horizontalArrangement = spacedBy(-StackPosterOverlap)) {
        titles.forEach { title ->
            VerticalMediaCard(
                title = "",
                imageUrl = title.posterUrl,
                width = StackPosterWidth,
                corner = StackPosterCorner,
                more = false,
                enabled = false,
            )
        }
    }
}

@Composable
internal fun LoreTitleRow(
    title: LoreTitle,
    seen: Boolean,
    modifier: Modifier = Modifier,
    watchlist: Boolean = false,
    tag: @Composable (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
) {
    Row(
        horizontalArrangement = spacedBy(12.dp),
        verticalAlignment = CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        LorePoster(
            url = title.posterUrl,
            watched = seen,
            watchlist = watchlist,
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
                style = TraktTheme.typography.cardTitle.copy(fontSize = 15.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            title.year?.let {
                Text(
                    text = it.toString(),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.cardSubtitle.copy(fontSize = 11.sp),
                    maxLines = 1,
                )
            }
        }

        onMoreClick?.let {
            LoreMoreButton(onClick = it)
        }
    }
}

@Composable
internal fun LoreMoreButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier
            .size(width = MoreButtonWidth, height = MoreButtonHeight)
            .onClick(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_more_vertical),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(MoreIconSize),
        )
    }
}

@Composable
internal fun LorePoster(
    url: String?,
    watched: Boolean,
    modifier: Modifier = Modifier,
    watchlist: Boolean = false,
) {
    VerticalMediaCard(
        title = "",
        imageUrl = url,
        width = PosterWidth,
        corner = PosterCorner,
        more = false,
        enabled = false,
        watched = watched,
        watchlist = watchlist,
        elevation = CardDefaults.cardElevation(
            defaultElevation = TraktTheme.colors.shadowSmall,
            pressedElevation = TraktTheme.colors.shadowSmall,
            disabledElevation = TraktTheme.colors.shadowSmall,
        ),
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
