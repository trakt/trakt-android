@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.profile.sections.favorites

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.core.favorites.FavoriteItem
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.MOBILE_EMPTY_IMAGE_1
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.MOBILE_EMPTY_IMAGE_2
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.MOBILE_EMPTY_IMAGE_3
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.toInstant
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.home.views.HomeEmptyView
import tv.trakt.trakt.core.profile.sections.favorites.context.movie.FavoriteMovieContextSheet
import tv.trakt.trakt.core.profile.sections.favorites.context.show.FavoriteShowContextSheet
import tv.trakt.trakt.core.profile.sections.favorites.views.FavoriteItemView
import tv.trakt.trakt.core.profile.sections.favorites.views.FavoritesYearLabel
import tv.trakt.trakt.core.profile.sections.favorites.views.toFavoritesYearHeaders
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

private val ChipRowGap = 3.75.dp

@Composable
internal fun ProfileFavoritesView(
    modifier: Modifier = Modifier,
    viewModel: ProfileFavoritesViewModel = koinViewModel(),
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onShowClick: (TraktId) -> Unit,
    onMovieClick: (TraktId) -> Unit,
    onMoreClick: () -> Unit,
    onShowsClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var showContextSheet by remember { mutableStateOf<Show?>(null) }
    var movieContextSheet by remember { mutableStateOf<Movie?>(null) }

    LaunchedEffect(state) {
        state.navigateShow?.let {
            viewModel.clearNavigation()
            onShowClick(it)
        }
        state.navigateMovie?.let {
            viewModel.clearNavigation()
            onMovieClick(it)
        }
    }

    ProfileFavoritesContent(
        state = state,
        modifier = modifier,
        headerPadding = headerPadding,
        contentPadding = contentPadding,
        onCollapse = viewModel::setCollapsed,
        onShowClick = { viewModel.navigateToShow(it) },
        onMovieClick = { viewModel.navigateToMovie(it) },
        onShowLongClick = { showContextSheet = it },
        onMovieLongClick = { movieContextSheet = it },
        onFavoritesClick = {
            if (state.loading == Done && !state.items.isNullOrEmpty()) {
                onMoreClick()
            }
        },
        onShowsClick = onShowsClick,
    )

    FavoriteShowContextSheet(
        shareSource = "favorites-menu",
        show = showContextSheet,
        onDismiss = { showContextSheet = null },
    )

    FavoriteMovieContextSheet(
        shareSource = "favorites-menu",
        movie = movieContextSheet,
        onDismiss = { movieContextSheet = null },
    )
}

@Composable
internal fun ProfileFavoritesContent(
    state: ProfileFavoritesState,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onCollapse: (collapsed: Boolean) -> Unit = {},
    onShowClick: (Show) -> Unit = {},
    onMovieClick: (Movie) -> Unit = {},
    onShowLongClick: (Show) -> Unit = {},
    onMovieLongClick: (Movie) -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onShowsClick: () -> Unit = {},
) {
    var animateCollapse by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(3.dp),
        modifier = modifier
            .animateContentSize(
                animationSpec = if (animateCollapse) spring() else snap(),
            ),
    ) {
        TraktSectionHeader(
            title = stringResource(R.string.list_title_favorites),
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
                    onFavoritesClick()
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
                                ContentEmptyView(
                                    onShowsClick = onShowsClick,
                                    modifier = Modifier.padding(contentPadding),
                                )
                            }

                            else -> {
                                ContentList(
                                    listItems = (state.items ?: emptyList()).toImmutableList(),
                                    collectionState = state.collection,
                                    contentPadding = contentPadding,
                                    onShowClick = onShowClick,
                                    onMovieClick = onMovieClick,
                                    onShowLongClick = onShowLongClick,
                                    onMovieLongClick = onMovieLongClick,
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
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    contentPadding: PaddingValues,
) {
    LazyRow(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        userScrollEnabled = false,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (visible) 1F else 0F),
    ) {
        items(count = 12) {
            Column(
                verticalArrangement = spacedBy(6.dp),
                modifier = Modifier.padding(bottom = ChipRowGap),
            ) {
                FavoritesYearLabel(year = null)
                VerticalMediaSkeletonCard(chipRatio = 0.66F)
            }
        }
    }
}

@Composable
private fun ContentList(
    listItems: ImmutableList<FavoriteItem>,
    collectionState: UserCollectionState,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues,
    onShowClick: (Show) -> Unit = {},
    onMovieClick: (Movie) -> Unit = {},
    onShowLongClick: (Show) -> Unit = {},
    onMovieLongClick: (Movie) -> Unit = {},
) {
    val currentList = remember { mutableIntStateOf(listItems.hashCode()) }
    val yearHeaders = remember(listItems) { listItems.toFavoritesYearHeaders() }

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
            key = { it.key },
        ) { item ->
            Column(
                verticalArrangement = spacedBy(6.dp),
                modifier = Modifier.animateItem(
                    fadeInSpec = null,
                    fadeOutSpec = null,
                ),
            ) {
                FavoritesYearLabel(year = yearHeaders[item.key])
                FavoriteItemView(
                    item = item,
                    showMore = true,
                    showMediaIcon = true,
                    watched = collectionState.isWatched(item.id, item.type, item.airedEpisodes),
                    watching = collectionState.isWatching(item.id, item.type, item.airedEpisodes),
                    watchlist = collectionState.isWatchlist(item.id, item.type),
                    onShowClick = {
                        if (item is FavoriteItem.ShowItem && !item.loading) {
                            onShowClick(item.show)
                        }
                    },
                    onMovieClick = {
                        if (item is FavoriteItem.MovieItem && !item.loading) {
                            onMovieClick(item.movie)
                        }
                    },
                    onShowLongClick = {
                        if (item is FavoriteItem.ShowItem && !item.loading) {
                            onShowLongClick(item.show)
                        }
                    },
                    onMovieLongClick = {
                        if (item is FavoriteItem.MovieItem && !item.loading) {
                            onMovieLongClick(item.movie)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ContentEmptyView(
    modifier: Modifier = Modifier,
    onShowsClick: () -> Unit,
) {
    val imageUrls = remember {
        val remoteConfig = Firebase.remoteConfig
        buildList {
            add(remoteConfig.getString(MOBILE_EMPTY_IMAGE_1).ifBlank { null })
            add(remoteConfig.getString(MOBILE_EMPTY_IMAGE_2).ifBlank { null })
            add(remoteConfig.getString(MOBILE_EMPTY_IMAGE_3).ifBlank { null })
        }
    }

    Column(
        verticalArrangement = spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = ChipRowGap),
    ) {
        FavoritesYearLabel(year = null)
        Box(modifier = Modifier.fillMaxWidth()) {
            VerticalMediaSkeletonCard(
                chipRatio = 0.66F,
                shimmer = false,
                modifier = Modifier.alpha(0F),
            )
            HomeEmptyView(
                text = stringResource(R.string.text_cta_favorites),
                buttonText = stringResource(R.string.link_text_discover_shows),
                backgroundImageUrl = imageUrls.getOrNull(0),
                backgroundImage = if (imageUrls.getOrNull(0) == null) R.drawable.ic_splash_background else null,
                onClick = onShowsClick,
                modifier = Modifier.matchParentSize(),
            )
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
        ProfileFavoritesContent(
            state = ProfileFavoritesState(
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
        ProfileFavoritesContent(
            state = ProfileFavoritesState(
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
private fun Preview4() {
    TraktTheme {
        ProfileFavoritesContent(
            state = ProfileFavoritesState(
                loading = Done,
                items = listOf(
                    FavoriteItem.ShowItem(
                        show = PreviewData.show1,
                        rank = 1,
                        listedAt = "2026-03-02T10:00:00Z".toInstant(),
                    ),
                    FavoriteItem.MovieItem(
                        movie = PreviewData.movie1,
                        rank = 2,
                        listedAt = "2025-11-20T10:00:00Z".toInstant(),
                    ),
                    FavoriteItem.ShowItem(
                        show = PreviewData.show2,
                        rank = 3,
                        listedAt = "2025-06-14T10:00:00Z".toInstant(),
                    ),
                    FavoriteItem.MovieItem(
                        movie = PreviewData.movie2,
                        rank = 4,
                        listedAt = "2024-01-05T10:00:00Z".toInstant(),
                    ),
                ).toImmutableList(),
            ),
        )
    }
}
