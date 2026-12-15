@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.home.sections.activity.features.history

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.activity.HomeActivityItem
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.core.home.sections.activity.sheets.HomeActivityItemSheet
import tv.trakt.trakt.core.home.sections.activity.views.ActivityEpisodeItemView
import tv.trakt.trakt.core.home.sections.activity.views.ActivityMovieItemView
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.EmptyHorizontalDoubleHeight
import tv.trakt.trakt.ui.components.EmptyListCard
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.mediacards.skeletons.EpisodeSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun HomeHistoryView(
    modifier: Modifier = Modifier,
    viewModel: HomeHistoryViewModel = koinViewModel(),
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onMoreClick: () -> Unit,
    onMovieClick: (TraktId) -> Unit,
    onShowClick: (TraktId) -> Unit,
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(
        state.navigateShow,
        state.navigateMovie,
        state.navigateEpisode,
    ) {
        state.navigateShow?.let {
            onShowClick(it)
            viewModel.clearNavigation()
        }
        state.navigateEpisode?.let {
            onEpisodeClick(it.first, it.second)
            viewModel.clearNavigation()
        }
        state.navigateMovie?.let {
            onMovieClick(it)
            viewModel.clearNavigation()
        }
    }

    var contextSheet by remember { mutableStateOf<HomeActivityItem?>(null) }

    HomeHistoryContent(
        state = state,
        modifier = modifier,
        headerPadding = headerPadding,
        contentPadding = contentPadding,
        onCollapse = viewModel::setCollapsed,
        onShowClick = {
            viewModel.navigateToShow(it.show)
        },
        onEpisodeClick = {
            viewModel.navigateToEpisode(
                show = it.show,
                episode = it.episode,
            )
        },
        onEpisodeLongClick = {
            contextSheet = it
        },
        onMovieClick = {
            viewModel.navigateToMovie(it)
        },
        onMovieLongClick = {
            contextSheet = it
        },
        onRateClick = viewModel::rateItem,
        onMoreClick = {
            if (state.loading.isLoading || state.items.isNullOrEmpty()) {
                return@HomeHistoryContent
            }
            onMoreClick()
        },
    )

    HomeActivityItemSheet(
        shareSource = "watch-history-menu",
        sheetItem = contextSheet,
        onDismiss = { contextSheet = null },
        onPlayRemoved = {
            viewModel.loadData(ignoreErrors = true)
        },
    )
}

@Composable
internal fun HomeHistoryContent(
    state: HomeHistoryState,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onShowClick: (HomeActivityItem.EpisodeItem) -> Unit = {},
    onEpisodeClick: (HomeActivityItem.EpisodeItem) -> Unit = {},
    onEpisodeLongClick: (HomeActivityItem.EpisodeItem) -> Unit = {},
    onMovieClick: (Movie) -> Unit = { },
    onMovieLongClick: (HomeActivityItem.MovieItem) -> Unit = {},
    onRateClick: (HomeActivityItem, Int?) -> Unit = { _, _ -> },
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
            title = stringResource(R.string.list_title_history),
            chevron = !state.items.isNullOrEmpty() || state.loading != Done,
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
                        when {
                            state.error != null -> {
                                Text(
                                    text =
                                        "${
                                            stringResource(
                                                R.string.error_text_unexpected_error_short,
                                            )
                                        }\n\n${state.error}",
                                    color = TraktTheme.colors.textSecondary,
                                    style = TraktTheme.typography.meta,
                                    maxLines = 10,
                                    modifier = Modifier.padding(contentPadding),
                                )
                            }

                            state.items?.isEmpty() == true -> {
                                EmptyListCard(
                                    height = EmptyHorizontalDoubleHeight,
                                    modifier = Modifier.padding(contentPadding),
                                )
                            }

                            else -> {
                                ContentList(
                                    listItems = (state.items ?: emptyList()).toImmutableList(),
                                    listRatings = (state.itemsRatings ?: emptyMap()).toImmutableMap(),
                                    contentPadding = contentPadding,
                                    onShowClick = onShowClick,
                                    onEpisodeClick = onEpisodeClick,
                                    onEpisodeLongClick = onEpisodeLongClick,
                                    onMovieClick = onMovieClick,
                                    onMovieLongClick = onMovieLongClick,
                                    onRateClick = onRateClick,
                                )
                            }
                        }
                    }
                }
            }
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
        items(count = 6) {
            EpisodeSkeletonCard()
        }
    }
}

@Composable
private fun ContentList(
    listItems: ImmutableList<HomeActivityItem>,
    listRatings: ImmutableMap<String, UserRating>,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues,
    onShowClick: (HomeActivityItem.EpisodeItem) -> Unit,
    onEpisodeClick: (HomeActivityItem.EpisodeItem) -> Unit,
    onEpisodeLongClick: (HomeActivityItem.EpisodeItem) -> Unit,
    onMovieClick: (Movie) -> Unit,
    onMovieLongClick: (HomeActivityItem.MovieItem) -> Unit,
    onRateClick: (HomeActivityItem, Int?) -> Unit,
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
            key = { it.id },
        ) { item ->
            when (item) {
                is HomeActivityItem.MovieItem -> {
                    ActivityMovieItemView(
                        item = item,
                        itemRating = listRatings[item.key],
                        onClick = { onMovieClick(item.movie) },
                        onLongClick = { onMovieLongClick(item) },
                        onRateClick = { onRateClick(item, it) },
                        moreButton = true,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                            ),
                    )
                }

                is HomeActivityItem.EpisodeItem -> {
                    ActivityEpisodeItemView(
                        item = item,
                        itemRating = listRatings[item.key],
                        onClick = { onEpisodeClick(item) },
                        onShowClick = { onShowClick(item) },
                        onLongClick = { onEpisodeLongClick(item) },
                        onRateClick = { onRateClick(item, it) },
                        moreButton = true,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                            ),
                    )
                }
            }
        }
    }
}

// Previews

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        HomeHistoryContent(
            state = HomeHistoryState(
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
        HomeHistoryContent(
            state = HomeHistoryState(
                loading = Loading,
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
private fun Preview3() {
    TraktTheme {
        HomeHistoryContent(
            state = HomeHistoryState(
                loading = Done,
                items = emptyList<HomeActivityItem>().toImmutableList(),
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
private fun Preview4() {
    TraktTheme {
        HomeHistoryContent(
            state = HomeHistoryState(
                loading = Done,
                items = persistentListOf(
                    HomeActivityItem.EpisodeItem(
                        id = 1,
                        user = PreviewData.user1,
                        userRating = null,
                        activity = "watch",
                        activityAt = nowUtcInstant(),
                        episode = PreviewData.episode1,
                        show = PreviewData.show1,
                    ),
                    HomeActivityItem.MovieItem(
                        id = 2,
                        user = PreviewData.user1,
                        userRating = null,
                        activity = "watch",
                        activityAt = nowUtcInstant(),
                        movie = PreviewData.movie1,
                    ),
                ),
                itemsRatings = persistentMapOf(
                    "${MediaType.Movie.value}-${PreviewData.movie1.ids.trakt.value}" to UserRating(
                        mediaId = PreviewData.movie1.ids.trakt,
                        mediaType = MediaType.Movie,
                        rating = 8,
                    ),
                ),
            ),
        )
    }
}
