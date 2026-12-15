@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.search

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tv.trakt.trakt.LocalCheckInVisibility
import tv.trakt.trakt.LocalRatePromptWatchedSince
import tv.trakt.trakt.common.core.search.SearchState
import tv.trakt.trakt.common.core.search.SearchViewModel
import tv.trakt.trakt.common.core.search.model.SearchFilter
import tv.trakt.trakt.common.core.search.model.SearchFilter.Lists
import tv.trakt.trakt.common.core.search.model.SearchFilter.Media
import tv.trakt.trakt.common.core.search.model.SearchFilter.Movies
import tv.trakt.trakt.common.core.search.model.SearchFilter.People
import tv.trakt.trakt.common.core.search.model.SearchFilter.Shows
import tv.trakt.trakt.common.core.search.model.SearchInput
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.main.MainSearchStateHolder
import tv.trakt.trakt.core.movies.ui.context.sheet.MovieContextSheet
import tv.trakt.trakt.core.search.features.game.showGameCard
import tv.trakt.trakt.core.search.features.game.ui.GameSearchCard
import tv.trakt.trakt.core.search.views.SearchGridItem
import tv.trakt.trakt.core.search.views.SearchHeader
import tv.trakt.trakt.core.search.views.searchHeaderHeight
import tv.trakt.trakt.core.shows.ui.context.sheet.ShowContextSheet
import tv.trakt.trakt.helpers.ScreenHeaderState
import tv.trakt.trakt.helpers.rememberHeaderState
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.mediacards.skeletons.CustomListSkeletonCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.HorizontalImageAspectRatio
import tv.trakt.trakt.ui.theme.TraktTheme

private val fadeSpec = tween<Float>(200)

@Composable
internal fun SearchScreen(
    viewModel: SearchViewModel,
    searchState: MainSearchStateHolder,
    onShowClick: (TraktId) -> Unit,
    onMovieClick: (TraktId) -> Unit,
    onPersonClick: ((TraktId) -> Unit),
    onListClick: ((CustomList) -> Unit),
    onUserClick: (User) -> Unit,
    onGameClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val localCheckInVisibility = LocalCheckInVisibility.current
    val localRateWatchedSince = LocalRatePromptWatchedSince.current
    val openedAt = rememberSaveable { nowUtcInstant() }

    val contentGridState = rememberLazyGridState()
    val searchFocusRequester = remember { FocusRequester() }
    val headerState = rememberHeaderState(height = searchHeaderHeight)

    var showContextSheet by remember { mutableStateOf<Show?>(null) }
    var movieContextSheet by remember { mutableStateOf<Movie?>(null) }

    DisposableEffect(Unit) {
        localCheckInVisibility.value = false
        localRateWatchedSince.value = openedAt

        onDispose {
            localCheckInVisibility.value = true
            localRateWatchedSince.value = null
        }
    }

    LaunchedEffect(state) {
        state.navigateShow?.let {
            viewModel.clearNavigation()
            onShowClick(it.ids.trakt)
        }
        state.navigateMovie?.let {
            viewModel.clearNavigation()
            onMovieClick(it.ids.trakt)
        }
        state.navigatePerson?.let {
            viewModel.clearNavigation()
            onPersonClick(it.ids.trakt)
        }
        state.navigateList?.let {
            viewModel.clearNavigation()
            onListClick(it)
        }
    }

    LaunchedEffect(searchState.searchInput) {
        viewModel.updateSearch(searchState.searchInput)
        contentGridState.scrollToItem(0)
    }

    LaunchedEffect(state.searching) {
        searchState.onSearchLoading(state.searching)
    }

    LaunchedEffect(searchState.searchState.requestFocus) {
        if (searchState.searchState.requestFocus) {
            headerState.resetOffset()
            val _ = runCatching {
                searchFocusRequester.requestFocus()
            }
            searchState.onFocusHandled()
        }
    }

    SearchScreenContent(
        state = state,
        contentGridState = contentGridState,
        headerState = headerState,
        queryState = searchState.queryState,
        searchFocusRequester = searchFocusRequester,
        onFilterClick = searchState.onSearchFilter,
        onShowClick = viewModel::navigateToShow,
        onShowLongClick = {
            if (!state.searching) {
                showContextSheet = it
            }
        },
        onMovieClick = viewModel::navigateToMovie,
        onMovieLongClick = {
            if (!state.searching) {
                movieContextSheet = it
            }
        },
        onPersonClick = viewModel::navigateToPerson,
        onListClick = viewModel::navigateToList,
        onUserClick = onUserClick,
        onGameClick = onGameClick,
    )

    ShowContextSheet(
        onListClick = onListClick,
        shareSource = "search-menu",
        show = showContextSheet,
        onDismiss = { showContextSheet = null },
    )

    MovieContextSheet(
        onListClick = onListClick,
        shareSource = "search-menu",
        movie = movieContextSheet,
        onDismiss = { movieContextSheet = null },
    )
}

@Composable
private fun SearchScreenContent(
    state: SearchState,
    contentGridState: LazyGridState,
    modifier: Modifier = Modifier,
    headerState: ScreenHeaderState = rememberHeaderState(height = searchHeaderHeight),
    queryState: TextFieldState = rememberTextFieldState(),
    searchFocusRequester: FocusRequester = remember { FocusRequester() },
    onFilterClick: (SearchFilter) -> Unit = {},
    onShowClick: (Show) -> Unit = {},
    onShowLongClick: (Show) -> Unit = {},
    onMovieClick: (Movie) -> Unit = {},
    onMovieLongClick: (Movie) -> Unit = {},
    onPersonClick: (Person) -> Unit = {},
    onListClick: (CustomList) -> Unit = {},
    onUserClick: (User) -> Unit = {},
    onGameClick: () -> Unit = {},
) {
    val isScrolledToTop by remember {
        derivedStateOf {
            contentGridState.firstVisibleItemIndex == 0 &&
                contentGridState.firstVisibleItemScrollOffset == 0
        }
    }

    LaunchedEffect(isScrolledToTop) {
        if (isScrolledToTop) {
            headerState.resetScrolled()
        }
    }

    LaunchedEffect(state.input) {
        headerState.resetOffset()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary)
            .nestedScroll(headerState.connection),
    ) {
        ScrollableBackdropImage(
            scrollState = contentGridState,
        )

        ContentList(
            state = state,
            listState = contentGridState,
            onShowClick = onShowClick,
            onShowLongClick = onShowLongClick,
            onMovieClick = onMovieClick,
            onMovieLongClick = onMovieLongClick,
            onPersonClick = onPersonClick,
            onListClick = onListClick,
            onUserClick = onUserClick,
            onGameClick = onGameClick,
            error = state.error,
        )

        SearchHeader(
            queryState = queryState,
            filter = state.input.filter,
            containerAlpha = if (headerState.scrolled && !isScrolledToTop) 0.98F else 0F,
            focusRequester = searchFocusRequester,
            onFilterClick = onFilterClick,
            modifier = Modifier.offset {
                IntOffset(0, headerState.connection.barOffset.fastRoundToInt())
            },
        )
    }
}

@Composable
private fun ContentList(
    state: SearchState,
    listState: LazyGridState,
    onShowClick: (Show) -> Unit,
    onMovieClick: (Movie) -> Unit,
    onShowLongClick: (Show) -> Unit,
    onMovieLongClick: (Movie) -> Unit,
    onPersonClick: (Person) -> Unit,
    onListClick: (CustomList) -> Unit,
    onUserClick: (User) -> Unit,
    onGameClick: () -> Unit,
    error: Exception? = null,
) {
    val topPadding = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding()
        .plus(searchHeaderHeight)
        .plus(4.dp)

    val contentPadding = PaddingValues(
        start = TraktTheme.spacing.mainPageHorizontalSpace,
        end = TraktTheme.spacing.mainPageHorizontalSpace,
        bottom = WindowInsets.navigationBars.asPaddingValues()
            .calculateBottomPadding()
            .plus(TraktTheme.size.navigationBarHeight)
            .plus(TraktTheme.spacing.mainPageBottomSpace),
    )

    val isSearching = remember(state.searching, state.searchResult?.items) {
        state.searching || state.searchResult?.items?.isNotEmpty() == true
    }

    LazyVerticalGrid(
        state = listState,
        cacheWindow = rememberCacheWindow(0.5F),
        columns = GridCells.Fixed(TraktTheme.size.mainGridColumns),
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainGridHorizontalSpace),
        verticalArrangement = spacedBy(TraktTheme.spacing.mainGridVerticalSpace),
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        if (!isSearching && state.input.query.isBlank()) {
            popularSearchesContent(
                state = state,
                topPadding = topPadding,
                onShowClick = onShowClick,
                onShowLongClick = onShowLongClick,
                onMovieClick = onMovieClick,
                onMovieLongClick = onMovieLongClick,
                onPersonClick = onPersonClick,
                onListClick = onListClick,
                onUserClick = onUserClick,
                error = error,
            )
        }

        if (isSearching) {
            searchingContent(
                state = state,
                topPadding = topPadding,
                onShowClick = onShowClick,
                onShowLongClick = onShowLongClick,
                onMovieClick = onMovieClick,
                onMovieLongClick = onMovieLongClick,
                onPersonClick = onPersonClick,
                onListClick = onListClick,
                onUserClick = onUserClick,
                onGameClick = onGameClick,
            )
        }

        if (error != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "${stringResource(R.string.error_text_unexpected_error_short)}\n\n$error",
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.meta,
                    maxLines = 10,
                )
            }
        }
    }
}

private fun LazyGridScope.popularSearchesContent(
    state: SearchState,
    topPadding: Dp,
    onShowClick: (Show) -> Unit,
    onShowLongClick: (Show) -> Unit,
    onMovieClick: (Movie) -> Unit,
    onMovieLongClick: (Movie) -> Unit,
    onPersonClick: (Person) -> Unit,
    onListClick: (CustomList) -> Unit,
    onUserClick: (User) -> Unit,
    error: Exception?,
) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        TraktHeader(
            title = when (state.input.filter) {
                Media, Shows, Movies -> stringResource(R.string.list_title_most_popular_searches)
                People -> stringResource(R.string.list_title_birthdays_this_month)
                Lists -> stringResource(R.string.list_title_popular_lists)
            },
            modifier = Modifier
                .padding(top = topPadding)
                .animateItem(
                    fadeInSpec = fadeSpec,
                    fadeOutSpec = fadeSpec,
                ),
        )
    }

    if (error == null) {
        val isLists = state.input.filter == Lists
        val popularItems = state.popularResults?.items ?: EmptyImmutableList

        if (popularItems.isEmpty() && state.popularLoading.isLoading) {
            loadingSkeletonsItems(isLists)
        } else {
            items(
                count = popularItems.size,
                span = when {
                    isLists -> {
                        { GridItemSpan(maxLineSpan) }
                    }
                    else -> {
                        null
                    }
                },
                key = { index -> "${popularItems[index].key}_popular" },
            ) { index ->
                val item = popularItems[index]
                SearchGridItem(
                    item = item,
                    filter = state.input.filter,
                    watched = state.collection.isWatched(item.id, item.type, item.airedEpisodes),
                    watching = state.collection.isWatching(item.id, item.type, item.airedEpisodes),
                    watchlist = state.collection.isWatchlist(item.id, item.type),
                    onShowClick = onShowClick,
                    onShowLongClick = onShowLongClick,
                    onMovieClick = onMovieClick,
                    onMovieLongClick = onMovieLongClick,
                    onPersonClick = onPersonClick,
                    onListClick = onListClick,
                    onUserClick = onUserClick,
                    modifier = Modifier
                        .padding(bottom = if (isLists) 3.dp else 6.dp)
                        .animateItem(
                            fadeInSpec = fadeSpec,
                            fadeOutSpec = fadeSpec,
                        ),
                )
            }
        }
    }
}

private fun LazyGridScope.searchingContent(
    state: SearchState,
    topPadding: Dp,
    onShowClick: (Show) -> Unit,
    onShowLongClick: (Show) -> Unit,
    onMovieClick: (Movie) -> Unit,
    onMovieLongClick: (Movie) -> Unit,
    onPersonClick: (Person) -> Unit,
    onListClick: (CustomList) -> Unit,
    onUserClick: (User) -> Unit,
    onGameClick: () -> Unit,
) {
    val resultItems = state.searchResult?.items ?: EmptyImmutableList

    item(span = { GridItemSpan(maxLineSpan) }) {
        TraktHeader(
            title = stringResource(state.input.filter.displayRes),
            modifier = Modifier
                .padding(top = topPadding)
                .animateItem(
                    fadeInSpec = fadeSpec,
                    fadeOutSpec = fadeSpec,
                ),
        )
    }

    if (state.showGameCard) {
        item(key = "game_card") {
            GameSearchCard(
                onClick = onGameClick,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .animateItem(
                        fadeInSpec = fadeSpec,
                        fadeOutSpec = fadeSpec,
                    ),
            )
        }
    }

    when {
        resultItems.isNotEmpty() -> {
            val isLists = state.input.filter == Lists
            items(
                count = resultItems.size,
                key = { index -> resultItems[index].key },
                span = when {
                    isLists -> {
                        { GridItemSpan(maxLineSpan) }
                    }
                    else -> {
                        null
                    }
                },
            ) { index ->
                val item = resultItems[index]
                SearchGridItem(
                    item = item,
                    filter = state.input.filter,
                    watched = state.collection.isWatched(item.id, item.type, item.airedEpisodes),
                    watching = state.collection.isWatching(item.id, item.type, item.airedEpisodes),
                    watchlist = state.collection.isWatchlist(item.id, item.type),
                    onShowClick = onShowClick,
                    onShowLongClick = onShowLongClick,
                    onMovieClick = onMovieClick,
                    onMovieLongClick = onMovieLongClick,
                    onPersonClick = onPersonClick,
                    onListClick = onListClick,
                    onUserClick = onUserClick,
                    modifier = Modifier
                        .padding(bottom = if (isLists) 3.dp else 6.dp)
                        .animateItem(
                            fadeInSpec = fadeSpec,
                            fadeOutSpec = fadeSpec,
                        ),
                )
            }
        }

        else -> {
            loadingSkeletonsItems(
                isLists = (state.input.filter == Lists),
            )
        }
    }
}

private fun LazyGridScope.loadingSkeletonsItems(isLists: Boolean = false) {
    if (isLists) {
        items(
            count = 12,
            span = { GridItemSpan(maxLineSpan) },
        ) {
            CustomListSkeletonCard(
                modifier = Modifier
                    .padding(bottom = 3.dp)
                    .aspectRatio(HorizontalImageAspectRatio)
                    .animateItem(
                        fadeInSpec = fadeSpec,
                        fadeOutSpec = fadeSpec,
                    ),
            )
        }
    } else {
        items(count = 12) {
            VerticalMediaSkeletonCard(
                chipRatio = 0.66F,
                chipSpacing = 8.dp,
                modifier = Modifier
                    .padding(bottom = 9.25.dp)
                    .animateItem(
                        fadeInSpec = fadeSpec,
                        fadeOutSpec = fadeSpec,
                    ),
            )
        }
    }
}

@Preview(
    device = "id:pixel_9",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "en",
)
@Composable
private fun Preview() {
    TraktTheme {
        SearchScreenContent(
            state = SearchState(),
            contentGridState = rememberLazyGridState(),
        )
    }
}

@Preview(
    device = "id:pixel_9",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "en",
)
@Composable
private fun GameKeywordPreview() {
    TraktTheme {
        SearchScreenContent(
            state = SearchState(
                input = SearchInput(query = "game"),
                searching = true,
            ),
            contentGridState = rememberLazyGridState(),
        )
    }
}
