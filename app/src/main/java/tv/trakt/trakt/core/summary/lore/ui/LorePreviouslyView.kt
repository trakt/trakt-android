package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.core.user.SpoilerState
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.common.ui.composables.LocalSpoilerState
import tv.trakt.trakt.common.ui.composables.spoilerBlur
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.core.summary.lore.model.isMustWatch
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme

private val TimelineWidth = 56.dp
private val PosterWidth = 48.dp
private val PosterHeight = 72.dp
private val ItemGap = 14.dp
private val LineWidth = 2.dp
private val CardPadding = 14.dp

@Composable
internal fun LorePreviouslyView(
    lore: MediaLore,
    mediaTitle: String,
    mediaPoster: String?,
    watched: LoreWatched,
    onRevealClick: () -> Unit,
    modifier: Modifier = Modifier,
    collection: UserCollectionState = UserCollectionState.Default,
    onTitleClick: (LoreTitle) -> Unit = {},
    onTitleMoreClick: ((LoreTitle) -> Unit)? = null,
) {
    val spoilersHidden = LocalSpoilerState.current.enabled
    var revealed by remember { mutableStateOf(persistentSetOf<String>()) }
    var expanded by rememberSaveable(lore) {
        mutableStateOf(listOfNotNull(lore.previously.lastOrNull()?.title?.key))
    }
    val hasShows = lore.previously.any { it.title.type == MediaType.Show }

    Column(
        verticalArrangement = spacedBy(14.dp),
        modifier = modifier,
    ) {
        TraktHeader(
            title = stringResource(R.string.header_movie_lore_previously),
            subtitle = stringResource(
                when {
                    hasShows -> R.string.text_movie_lore_previously_caption_titles
                    else -> R.string.text_movie_lore_previously_caption
                },
            ),
        )

        Column {
            lore.previously.forEach { recap ->
                val title = recap.title
                val seen = watched.isSeen(title)

                LoreTimelineItem(
                    hasNext = true,
                    node = {
                        LoreTimelinePoster(
                            url = title.posterUrl,
                            watched = seen,
                            watchlist = collection.isWatchlist(title.id, title.type),
                            modifier = Modifier.onClick { onTitleClick(title) },
                        )
                    },
                ) {
                    LoreRecapCard(
                        recap = recap,
                        mustWatch = lore.isMustWatch(title) && !seen,
                        guarded = spoilersHidden && !seen && title.key !in revealed,
                        expanded = title.key in expanded,
                        onToggleClick = {
                            expanded = when (title.key) {
                                in expanded -> expanded - title.key
                                else -> expanded + title.key
                            }
                        },
                        onRevealClick = {
                            revealed = revealed.adding(title.key)
                            onRevealClick()
                        },
                        onMoreClick = onTitleMoreClick?.let { { it(title) } },
                    )
                }
            }

            LoreTimelineItem(
                hasNext = false,
                node = {
                    Box(
                        modifier = Modifier
                            .border(1.5.dp, TraktTheme.colors.accent, RoundedCornerShape(11.dp))
                            .padding(3.dp),
                    ) {
                        LoreTimelinePoster(
                            url = mediaPoster,
                            watched = false,
                        )
                    }
                },
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = PosterHeight + 6.dp)
                        .padding(start = 1.dp),
                ) {
                    Text(
                        text = stringResource(R.string.text_movie_lore_up_next_title, mediaTitle),
                        color = TraktTheme.colors.textPrimary,
                        style = TraktTheme.typography.paragraphSmall,
                    )
                }
            }
        }
    }
}

@Composable
internal fun LoreTimelineItem(
    hasNext: Boolean,
    node: @Composable () -> Unit,
    nodeWidth: Dp = TimelineWidth,
    lineTop: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val gap = if (hasNext) ItemGap else 0.dp

    Row(
        horizontalArrangement = spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .width(nodeWidth)
                .fillMaxHeight(),
        ) {
            if (hasNext) {
                Box(
                    modifier = Modifier
                        .padding(top = lineTop)
                        .fillMaxHeight()
                        .width(LineWidth)
                        .background(TraktTheme.colors.accent),
                )
            }
            Box(modifier = Modifier.padding(bottom = gap)) {
                node()
            }
        }

        Box(
            modifier = Modifier
                .weight(1F)
                .padding(bottom = gap),
        ) {
            content()
        }
    }
}

@Composable
private fun LoreTimelinePoster(
    url: String?,
    watched: Boolean,
    modifier: Modifier = Modifier,
    watchlist: Boolean = false,
) {
    Box(modifier = modifier.size(width = PosterWidth, height = PosterHeight)) {
        VerticalMediaCard(
            title = "",
            titleStyle = TraktTheme.typography.buttonTertiary.copy(
                fontSize = 10.sp,
            ),
            imageUrl = url,
            width = PosterWidth,
            corner = 8.dp,
            more = false,
            enabled = false,
            watched = watched,
            watchlist = watchlist,
            modifier = Modifier.width(PosterWidth),
        )
    }
}

@Composable
private fun LoreRecapCard(
    recap: MediaLore.Recap,
    mustWatch: Boolean,
    guarded: Boolean,
    expanded: Boolean,
    onToggleClick: () -> Unit,
    onRevealClick: () -> Unit,
    onMoreClick: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, shape = shape)
            .heightIn(min = PosterHeight)
            .background(TraktTheme.colors.panelCardContainer, shape)
            .onClick(onClick = onToggleClick)
            .padding(CardPadding),
    ) {
        Row(
            horizontalArrangement = spacedBy(8.dp),
            verticalAlignment = CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PosterHeight - CardPadding * 2),
        ) {
            Column(
                verticalArrangement = spacedBy(1.dp),
                modifier = Modifier.weight(1F),
            ) {
                if (mustWatch) {
                    LoreMustWatchTag(
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    text = recap.title.title,
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.cardTitle.copy(fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                recap.title.year?.let {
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

            Icon(
                painter = painterResource(R.drawable.ic_chevron_down_small),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(14.dp)
                    .rotate(if (expanded) 180F else 0F),
            )
        }

        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CardPadding)
                    .then(
                        when {
                            guarded -> {
                                Modifier
                                    .spoilerBlur()
                                    .onClick(onClick = onRevealClick)
                            }
                            else -> {
                                Modifier
                            }
                        },
                    ),
            ) {
                LoreMarkdown(
                    text = recap.summary,
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.paragraphSmaller.copy(
                        fontSize = 13.sp,
                        lineHeight = 1.4.em,
                    ),
                )
            }
        }
    }
}

@Composable
private fun LoreMustWatchTag(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.tag_text_movie_lore_must_watch),
        color = TraktTheme.colors.tagChipContentOnAccent,
        style = TraktTheme.typography.meta,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(100))
            .background(TraktTheme.colors.accent)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        LorePreviouslyView(
            lore = PreviewLore,
            mediaTitle = "Dune: Part Two",
            mediaPoster = null,
            watched = LoreWatched(
                movieIds = persistentSetOf(TraktId(1)),
                showIds = persistentSetOf(),
            ),
            onRevealClick = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun NothingSeenPreview() {
    TraktThemePreview {
        LorePreviouslyView(
            lore = PreviewLoreWithShow,
            mediaTitle = "Dune: Part Two",
            mediaPoster = null,
            watched = LoreWatched.None,
            onRevealClick = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun SpoilersHiddenPreview() {
    TraktThemePreview {
        CompositionLocalProvider(LocalSpoilerState provides SpoilerState(enabled = true)) {
            LorePreviouslyView(
                lore = PreviewLoreWithShow,
                mediaTitle = "Dune: Part Two",
                mediaPoster = null,
                watched = LoreWatched.None,
                onRevealClick = {},
            )
        }
    }
}
