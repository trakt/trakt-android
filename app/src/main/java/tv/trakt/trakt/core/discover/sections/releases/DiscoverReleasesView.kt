@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.discover.sections.releases

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.calendar.CalendarItem
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.calendar.ui.context.sheet.CalendarEpisodeContextSheet
import tv.trakt.trakt.core.discover.sections.releases.model.ReleaseType
import tv.trakt.trakt.core.discover.sections.releases.views.EpisodeReleasesItemView
import tv.trakt.trakt.core.discover.sections.releases.views.MovieReleasesItemView
import tv.trakt.trakt.core.movies.ui.context.sheet.MovieContextSheet
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.EmptyListCard
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.components.chips.FilterChipGroup
import tv.trakt.trakt.ui.components.mediacards.skeletons.EpisodeSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun DiscoverReleasesView(
    modifier: Modifier = Modifier,
    viewModel: DiscoverReleasesViewModel,
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onShowClick: (TraktId) -> Unit = {},
    onMovieClick: (TraktId) -> Unit = {},
    onListClick: (CustomList) -> Unit,
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit = { _, _ -> },
    onMoreClick: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var contextEpisodeSheet by remember { mutableStateOf<CalendarItem.EpisodeItem?>(null) }
    var contextMovieSheet by remember { mutableStateOf<Movie?>(null) }

    DiscoverReleasesContent(
        state = state,
        modifier = modifier,
        headerPadding = headerPadding,
        contentPadding = contentPadding,
        onCollapse = viewModel::setCollapsed,
        onMoreClick = {
            if (!state.loading.isLoading) {
                onMoreClick()
            }
        },
        onShowClick = onShowClick,
        onMovieClick = onMovieClick,
        onEpisodeClick = onEpisodeClick,
        onTypeClick = viewModel::setType,
        onLongClick = {
            if (state.loading.isLoading) {
                return@DiscoverReleasesContent
            }
            when (it) {
                is CalendarItem.MovieItem -> contextMovieSheet = it.movie
                is CalendarItem.EpisodeItem -> contextEpisodeSheet = it
            }
        },
    )

    CalendarEpisodeContextSheet(
        onListClick = onListClick,
        shareSource = "releases-menu",
        item = contextEpisodeSheet,
        onDismiss = { contextEpisodeSheet = null },
    )

    MovieContextSheet(
        onListClick = onListClick,
        shareSource = "releases-menu",
        movie = contextMovieSheet,
        onDismiss = { contextMovieSheet = null },
    )
}

@Composable
internal fun DiscoverReleasesContent(
    state: DiscoverReleasesState,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onShowClick: (TraktId) -> Unit = {},
    onMovieClick: (TraktId) -> Unit = {},
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit = { _, _ -> },
    onTypeClick: (ReleaseType) -> Unit = {},
    onLongClick: (CalendarItem) -> Unit = {},
    onMoreClick: () -> Unit = {},
    onCollapse: (collapsed: Boolean) -> Unit = {},
) {
    var animateCollapse by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier
            .animateContentSize(
                animationSpec = if (animateCollapse) spring() else snap(),
            ),
    ) {
        TraktSectionHeader(
            title = stringResource(R.string.list_title_releases),
            collapsed = state.collapsed ?: false,
            onCollapseClick = {
                animateCollapse = true
                val current = (state.collapsed ?: false)
                onCollapse(!current)
            },
            modifier = Modifier
                .padding(headerPadding)
                .onClick(enabled = state.loading == Done) {
                    onMoreClick()
                },
        )

        if (state.collapsed != true) {
            ContentFilters(
                selected = state.type,
                headerPadding = headerPadding,
                onTypeClick = onTypeClick,
            )

            Crossfade(
                targetState = state.loading,
                animationSpec = tween(200),
            ) { loading ->
                when (loading) {
                    Idle, Loading -> {
                        ContentLoadingList(
                            visible = loading.isLoading,
                            contentPadding = contentPadding,
                        )
                    }

                    Done -> {
                        if (state.error != null) {
                            Text(
                                text = "${
                                    stringResource(
                                        R.string.error_text_unexpected_error_short,
                                    )
                                }\n\n${state.error}",
                                color = TraktTheme.colors.textSecondary,
                                style = TraktTheme.typography.meta,
                                maxLines = 10,
                                modifier = Modifier.padding(contentPadding),
                            )
                        } else if (state.items.isNullOrEmpty()) {
                            EmptyListCard(
                                height = 150.dp,
                                modifier = Modifier
                                    .padding(contentPadding),
                            )
                        } else {
                            ContentList(
                                listItems = state.items,
                                contentPadding = contentPadding,
                                onShowClick = onShowClick,
                                onMovieClick = onMovieClick,
                                onEpisodeClick = onEpisodeClick,
                                onLongClick = onLongClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContentFilters(
    selected: ReleaseType,
    headerPadding: PaddingValues,
    onTypeClick: (ReleaseType) -> Unit,
) {
    FilterChipGroup(
        paddingHorizontal = headerPadding,
        paddingVertical = PaddingValues(bottom = 3.dp),
    ) {
        for (type in ReleaseType.entries) {
            FilterChip(
                selected = selected == type,
                text = stringResource(type.textRes),
                leadingContent = {
                    Icon(
                        painter = painterResource(type.iconRes),
                        contentDescription = null,
                        tint = TraktTheme.colors.textPrimaryOnAccent,
                        modifier = Modifier.size(type.iconSize),
                    )
                },
                onClick = { onTypeClick(type) },
            )
        }
    }
}

@Composable
private fun ContentLoadingList(
    visible: Boolean = true,
    contentPadding: PaddingValues,
) {
    LazyRow(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (visible) 1F else 0F),
    ) {
        items(count = 8) {
            EpisodeSkeletonCard()
        }
    }
}

@Composable
private fun ContentList(
    listItems: ImmutableList<CalendarItem>,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues,
    onShowClick: (TraktId) -> Unit,
    onMovieClick: (TraktId) -> Unit,
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit,
    onLongClick: (CalendarItem) -> Unit,
) {
    val currentList = remember { mutableIntStateOf(listItems.hashCode()) }

    LaunchedEffect(listItems) {
        val hashCode = listItems.hashCode()
        if (currentList.intValue != hashCode) {
            currentList.intValue = hashCode
            listState.animateScrollToItem(0)
        }
    }

    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
    ) {
        items(
            items = listItems,
            key = { it.id.value },
        ) { item ->
            when (item) {
                is CalendarItem.MovieItem -> {
                    MovieReleasesItemView(
                        item = item,
                        onClick = onMovieClick,
                        onLongClick = { onLongClick(item) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                    )
                }

                is CalendarItem.EpisodeItem -> {
                    EpisodeReleasesItemView(
                        item = item,
                        midReleases = true,
                        onClick = { onEpisodeClick(item.show.ids.trakt, item.episode) },
                        onShowClick = { onShowClick(item.show.ids.trakt) },
                        onLongClick = { onLongClick(item) },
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

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        DiscoverReleasesContent(
            state = DiscoverReleasesState(
                loading = Idle,
            ),
        )
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview2() {
    TraktTheme {
        DiscoverReleasesContent(
            state = DiscoverReleasesState(
                loading = Loading,
            ),
        )
    }
}
