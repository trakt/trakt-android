package tv.trakt.trakt.core.discover.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Images.Size.Thumb
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.discover.DiscoverItem
import tv.trakt.trakt.common.model.discover.DiscoverItem.MovieItem
import tv.trakt.trakt.common.model.discover.DiscoverItem.ShowItem
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.movies.ui.MovieMetaFooter
import tv.trakt.trakt.core.people.follow.ui.namesLabel
import tv.trakt.trakt.core.shows.ui.ShowMetaFooter
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.PanelMediaCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.PanelMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AllDiscoverListView(
    state: LazyListState,
    collectionState: UserCollectionState,
    filter: MediaMode,
    items: ImmutableList<DiscoverItem>,
    modifier: Modifier = Modifier,
    followedPeople: ImmutableMap<String, ImmutableList<Person>> = persistentMapOf(),
    title: @Composable (() -> Unit)? = null,
    loading: Boolean,
    loadingMore: Boolean,
    filtered: Boolean = false,
    onItemClick: (DiscoverItem) -> Unit = {},
    onItemLongClick: (DiscoverItem) -> Unit = {},
    onEndOfList: () -> Unit = {},
) {
    val contentPadding = PaddingValues(
        start = TraktTheme.spacing.mainPageHorizontalSpace,
        end = TraktTheme.spacing.mainPageHorizontalSpace,
        top = WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding(),
        bottom = WindowInsets.navigationBars.asPaddingValues()
            .calculateBottomPadding()
            .plus(TraktTheme.size.navigationBarHeight * 2),
    )

    val isScrolledToBottom by remember(items.size) {
        derivedStateOf {
            state.firstVisibleItemIndex >= (items.size - 5)
        }
    }

    LaunchedEffect(isScrolledToBottom) {
        if (isScrolledToBottom) {
            onEndOfList()
        }
    }

    LazyColumn(
        state = state,
        cacheWindow = rememberCacheWindow(0.5F),
        verticalArrangement = spacedBy(0.dp),
        contentPadding = contentPadding,
        overscrollEffect = null,
        modifier = modifier,
    ) {
        if (title != null) {
            item { title() }
        }

        listItems(
            items = items,
            followedPeople = followedPeople,
            loading = loading,
            collectionState = collectionState,
            mediaIcon = (filter == MediaMode.Media),
            onClick = onItemClick,
            onLongClick = onItemLongClick,
        )

        if (loading && items.isEmpty()) {
            items(5) {
                PanelMediaSkeletonCard(
                    modifier = Modifier
                        .padding(bottom = TraktTheme.spacing.mainListVerticalSpace)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }
        } else if (loadingMore) {
            item {
                PanelMediaSkeletonCard(
                    modifier = Modifier
                        .padding(bottom = TraktTheme.spacing.mainListVerticalSpace)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }
        }

        if (items.isEmpty() && !loading) {
            item {
                ContentEmptyView(
                    filtered = filtered,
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

private fun LazyListScope.listItems(
    items: ImmutableList<DiscoverItem>,
    followedPeople: ImmutableMap<String, ImmutableList<Person>>,
    collectionState: UserCollectionState,
    mediaIcon: Boolean,
    loading: Boolean,
    onClick: ((DiscoverItem) -> Unit)? = null,
    onLongClick: ((DiscoverItem) -> Unit)? = null,
) {
    items(
        items = items,
        key = { it.key },
    ) { item ->
        when (item) {
            is ShowItem -> {
                ShowListItem(
                    item = item,
                    people = followedPeople[item.key],
                    enabled = !loading,
                    watched = collectionState.isWatched(item.id, item.type, item.airedEpisodes),
                    watching = collectionState.isWatching(item.id, item.type, item.airedEpisodes),
                    watchlist = collectionState.isWatchlist(item.id, item.type),
                    mediaIcon = mediaIcon,
                    onClick = onClick?.let { { it(item) } },
                    onLongClick = onLongClick?.let { { it(item) } },
                    modifier = Modifier
                        .padding(bottom = TraktTheme.spacing.mainListVerticalSpace)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }

            is MovieItem -> {
                MovieListItem(
                    item = item,
                    people = followedPeople[item.key],
                    enabled = !loading,
                    watched = collectionState.isWatched(item.id, item.type, item.airedEpisodes),
                    watchlist = collectionState.isWatchlist(item.id, item.type),
                    mediaIcon = mediaIcon,
                    onClick = onClick?.let { { it(item) } },
                    onLongClick = onLongClick?.let { { it(item) } },
                    modifier = Modifier
                        .padding(bottom = TraktTheme.spacing.mainListVerticalSpace)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }
        }
    }
}

@Composable
private fun ShowListItem(
    item: ShowItem,
    people: ImmutableList<Person>?,
    enabled: Boolean,
    watched: Boolean,
    watching: Boolean,
    watchlist: Boolean,
    modifier: Modifier = Modifier,
    mediaIcon: Boolean,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val genresText = item.show.genres.take(2)
        .map { stringResource(it.displayStringRes) }
        .joinToString(", ")

    PanelMediaCard(
        enabled = enabled,
        title = item.show.title,
        titleOriginal = item.show.titleOriginal,
        subtitle = people?.namesLabel() ?: genresText,
        contentImageUrl = item.images?.getPosterUrl(),
        containerImageUrl = item.images?.getFanartUrl(Thumb),
        watched = watched,
        watching = watching,
        watchlist = watchlist,
        onClick = onClick,
        onImageClick = onClick,
        onLongClick = onLongClick,
        footerContent = {
            ShowMetaFooter(
                show = item.show,
                mediaIcon = mediaIcon,
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun MovieListItem(
    item: MovieItem,
    people: ImmutableList<Person>?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    mediaIcon: Boolean,
    watched: Boolean,
    watchlist: Boolean,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val genresText = item.movie.genres.take(2)
        .map { stringResource(it.displayStringRes) }
        .joinToString(", ")

    PanelMediaCard(
        enabled = enabled,
        title = item.movie.title,
        titleOriginal = item.movie.titleOriginal,
        subtitle = people?.namesLabel() ?: genresText,
        contentImageUrl = item.images?.getPosterUrl(),
        containerImageUrl = item.images?.getFanartUrl(Thumb),
        watched = watched,
        watchlist = watchlist,
        onClick = onClick,
        onImageClick = onClick,
        onLongClick = onLongClick,
        footerContent = {
            MovieMetaFooter(
                movie = item.movie,
                mediaIcon = mediaIcon,
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun ContentEmptyView(
    filtered: Boolean,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(
            if (filtered) R.string.list_placeholder_no_filter_results else R.string.list_placeholder_empty,
        ),
        color = TraktTheme.colors.textSecondary,
        style = TraktTheme.typography.heading6,
        modifier = modifier,
    )
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun AllDiscoverListViewPreview() {
    TraktTheme {
        AllDiscoverListView(
            state = LazyListState(),
            collectionState = UserCollectionState.Default,
            filter = MediaMode.Media,
            loading = false,
            loadingMore = false,
            items = listOf(
                ShowItem(
                    show = PreviewData.show1,
                ),
                MovieItem(
                    movie = PreviewData.movie1,
                ),
            ).toImmutableList(),
        )
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun AllDiscoverListViewFilteredEmptyPreview() {
    TraktTheme {
        AllDiscoverListView(
            state = LazyListState(),
            collectionState = UserCollectionState.Default,
            filter = MediaMode.Media,
            loading = false,
            loadingMore = false,
            filtered = true,
            items = EmptyImmutableList,
        )
    }
}
