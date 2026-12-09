@file:OptIn(ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.shows.features.seasons.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.coil.withFallback
import tv.trakt.trakt.common.helpers.extensions.onClickCombined
import tv.trakt.trakt.common.helpers.extensions.relativeDateTimeString
import tv.trakt.trakt.common.helpers.extensions.rememberDurationFormat
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.summary.shows.features.seasons.model.EpisodeItem
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.SpoilerBlur
import tv.trakt.trakt.ui.components.chips.InfoChip
import tv.trakt.trakt.ui.components.mediacards.HorizontalMediaCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.EpisodeSkeletonCard
import tv.trakt.trakt.ui.extensions.scrollToItemIfHidden
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun ShowEpisodesList(
    isLoading: Boolean,
    show: Show?,
    season: Int?,
    episodes: ImmutableList<EpisodeItem>,
    highlightedEpisode: Int?,
    spoilersHidden: Boolean,
    onEpisodeClick: (episode: EpisodeItem) -> Unit,
    onCheckClick: (episode: EpisodeItem) -> Unit,
    onCheckLongClick: (episode: EpisodeItem) -> Unit,
    onMoreClick: (episode: EpisodeItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    var currentSeason by remember { mutableIntStateOf(season ?: 0) }
    LaunchedEffect(season) {
        if (currentSeason != season) {
            listState.animateScrollToItem(0)
            currentSeason = season ?: 0
        }
    }

    var initialScrolled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(episodes) {
        if (initialScrolled || episodes.isEmpty()) {
            return@LaunchedEffect
        }
        initialScrolled = true

        val highlightedIndex = episodes.indexOfFirst { it.episode.number == highlightedEpisode }
        val lastWatchedIndex = episodes.indexOfLast { it.isWatched }
        val anchorIndex = when {
            highlightedIndex >= 0 -> highlightedIndex
            lastWatchedIndex >= 0 -> (lastWatchedIndex + 1).coerceAtMost(episodes.lastIndex)
            else -> return@LaunchedEffect
        }
        listState.scrollToItemIfHidden(anchorIndex)
    }

    Crossfade(
        targetState = isLoading,
        animationSpec = tween(200),
    ) { loading ->
        if (loading) {
            LazyRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TraktTheme.spacing.mainRowSpace),
                contentPadding = contentPadding,
            ) {
                items(count = 3) {
                    EpisodeSkeletonCard()
                }
            }
        } else {
            LazyRow(
                state = listState,
                cacheWindow = rememberCacheWindow(1F),
                horizontalArrangement = Arrangement.spacedBy(TraktTheme.spacing.mainRowSpace),
                contentPadding = contentPadding,
                modifier = modifier.fillMaxWidth(),
            ) {
                items(
                    items = episodes,
                    key = { item -> item.episode.ids.trakt.value },
                ) { item ->
                    val isReleased = item.episode.rememberReleased()
                    val isHighlighted = item.episode.number == highlightedEpisode

                    HorizontalMediaCard(
                        title = "",
                        more = item.isWatched || isReleased,
                        watched = item.isWatched,
                        highlighted = isHighlighted,
                        containerImageUrl = when {
                            !isReleased -> {
                                show?.images?.getFanartUrl()
                            }
                            spoilersHidden && !item.isWatched -> {
                                show?.images?.getFanartUrl()
                            }
                            else -> {
                                item.episode.images?.getScreenshotUrl()
                                    .withFallback(show?.images?.getFanartUrl())
                            }
                        },
                        onClick = { onEpisodeClick(item) },
                        onLongClick = {
                            if (item.isWatched || isReleased) {
                                onMoreClick(item)
                            }
                        },
                        cardContent = {
                            if (!isReleased) {
                                InfoChip(
                                    text = item.episode.releasedAt?.toLocal()?.relativeDateTimeString() ?: "TBA",
                                    iconPainter = painterResource(R.drawable.ic_calendar_upcoming),
                                    containerColor = TraktTheme.colors.chipContainerOnContent,
                                )
                            } else {
                                val runtime = item.episode.runtime?.inWholeMinutes
                                if (runtime != null) {
                                    InfoChip(
                                        text = rememberDurationFormat(runtime),
                                        containerColor = TraktTheme.colors.chipContainerOnContent,
                                    )
                                }
                            }
                        },
                        footerContent = {
                            Row(
                                verticalAlignment = CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                    modifier = Modifier.weight(1F, fill = false),
                                ) {
                                    SpoilerBlur(
                                        hidden = spoilersHidden && !item.isWatched,
                                        type = MediaType.Episode,
                                    ) {
                                        Text(
                                            text = item.episode.title,
                                            style = TraktTheme.typography.cardTitle,
                                            color = TraktTheme.colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Text(
                                        text = item.episode.seasonEpisode.toDisplayString(),
                                        style = TraktTheme.typography.cardSubtitle,
                                        color = TraktTheme.colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(start = 12.dp, end = 4.dp)
                                        .size(23.dp),
                                ) {
                                    when {
                                        item.isLoading -> {
                                            FilmProgressIndicator(
                                                size = 18.dp,
                                                modifier = Modifier
                                                    .graphicsLayer {
                                                        translationX = 2.dp.toPx()
                                                    },
                                            )
                                        }
                                        isReleased && !item.isWatched && item.isCheckable -> {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_check_2),
                                                contentDescription = null,
                                                tint = TraktTheme.colors.textPrimary,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .onClickCombined(
                                                        onClick = {
                                                            onCheckClick(item)
                                                        },
                                                        onLongClick = {
                                                            onCheckLongClick(item)
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                    )
                }
            }
        }
    }
}
