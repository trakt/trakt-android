package tv.trakt.trakt.app.core.lists.details.personal

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import tv.trakt.trakt.app.common.ui.GenericErrorView
import tv.trakt.trakt.app.common.ui.mediacards.VerticalMediaCard
import tv.trakt.trakt.app.core.details.lists.ListPrivacySubtitle
import tv.trakt.trakt.app.core.details.lists.details.media.model.ListMediaItem
import tv.trakt.trakt.app.core.details.ui.BackdropImage
import tv.trakt.trakt.app.core.lists.details.personal.PersonalListConfig.PERSONAL_LIST_NEXT_PAGE_OFFSET
import tv.trakt.trakt.app.core.lists.details.personal.PersonalListConfig.PERSONAL_LIST_PAGE_LIMIT
import tv.trakt.trakt.app.core.lists.model.ListSortValues
import tv.trakt.trakt.app.core.lists.views.ListMediaItemCard
import tv.trakt.trakt.app.core.lists.views.ListSortControls
import tv.trakt.trakt.app.core.lists.views.ListSortSubtitle
import tv.trakt.trakt.app.helpers.extensions.requestSafeFocus
import tv.trakt.trakt.app.ui.theme.TraktTheme
import tv.trakt.trakt.common.helpers.extensions.rememberDurationFormat
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.sorting.Sorting
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.resources.R
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun PersonalListScreen(
    viewModel: PersonalListViewModel,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToEpisode: (showId: TraktId, episode: Episode) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val listPrivacy = remember {
        CustomList.Privacy.fromString(viewModel.destination.listPrivacy)
    }
    val listItemCount = viewModel.destination.listItemCount

    PersonalListContent(
        state = state,
        listName = viewModel.destination.listName,
        listSubtitle = {
            if (listPrivacy != null || listItemCount != null) {
                ListPrivacySubtitle(
                    privacy = listPrivacy,
                    itemCount = listItemCount,
                )
            }
        },
        onShowClick = onNavigateToShow,
        onMovieClick = onNavigateToMovie,
        onEpisodeClick = onNavigateToEpisode,
        onLoadNextPage = { viewModel.loadNextDataPage() },
        onSortingChange = viewModel::setSorting,
    )
}

@Composable
internal fun PersonalListContent(
    state: PersonalListState,
    listName: String,
    listSubtitle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onShowClick: (TraktId) -> Unit,
    onMovieClick: (TraktId) -> Unit,
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit,
    onLoadNextPage: () -> Unit,
    onSortingChange: ((Sorting) -> Unit)? = null,
    showWatchlist: Boolean = true,
) {
    var focusedItem by remember { mutableStateOf<ListMediaItem?>(null) }
    var focusedItemId by rememberSaveable { mutableStateOf<String?>(null) }
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }

    LaunchedEffect(Unit) {
        delay(500.milliseconds)
        focusRequesters[focusedItemId]?.requestSafeFocus()
    }

    Box(
        contentAlignment = Alignment.TopStart,
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary)
            .focusProperties {
                onEnter = {
                    focusRequesters[focusedItemId]?.requestSafeFocus()
                }
            },
    ) {
        BackdropImage(
            imageUrl = focusedItem?.images?.getFanartUrl(Images.Size.Full),
            saturation = 0F,
            crossfade = true,
        )

        val gridSpace = TraktTheme.spacing.mainGridSpace
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = TraktTheme.size.verticalMediaCardSize),
            horizontalArrangement = Arrangement.spacedBy(gridSpace),
            verticalArrangement = Arrangement.spacedBy(gridSpace * 2),
            contentPadding = PaddingValues(
                start = TraktTheme.spacing.mainContentStartSpace,
                end = TraktTheme.spacing.mainContentEndSpace,
                top = 30.dp,
                bottom = TraktTheme.spacing.mainContentVerticalSpace,
            ),
            overscrollEffect = null,
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val firstItemFocusRequester = {
                    state.items?.firstOrNull()
                        ?.let { focusRequesters[it.key] }
                        ?: FocusRequester.Default
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1F)
                            .focusProperties {
                                down = firstItemFocusRequester()
                            }
                            .focusable(enabled = onSortingChange == null),
                    ) {
                        Text(
                            text = listName,
                            color = TraktTheme.colors.textPrimary,
                            style = TraktTheme.typography.heading4,
                            overflow = TextOverflow.Ellipsis,
                        )
                        listSubtitle()
                    }

                    if (onSortingChange != null) {
                        ListSortControls(
                            sorting = state.sorting,
                            loading = state.isLoading && !state.items.isNullOrEmpty(),
                            onSortingChange = onSortingChange,
                            modifier = Modifier.focusProperties {
                                down = firstItemFocusRequester()
                            },
                        )
                    }
                }
            }

            if (state.isLoading && state.items.isNullOrEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FilmProgressIndicator(
                        modifier = Modifier.focusable(),
                    )
                }
            } else if (!state.items.isNullOrEmpty()) {
                items(
                    count = state.items.size,
                    key = { index -> state.items[index].key },
                ) { index ->
                    val item = state.items[index]

                    val focusRequester = remember(item.key) {
                        focusRequesters.getOrPut(item.key) {
                            FocusRequester()
                        }
                    }

                    ListMediaItemCard(
                        item = item,
                        collection = state.collection,
                        sorting = state.itemsSorting,
                        enabled = !state.isLoadingPage,
                        onShowClick = onShowClick,
                        onMovieClick = onMovieClick,
                        onEpisodeClick = onEpisodeClick,
                        showWatchlist = showWatchlist,
                        modifier = Modifier
                            .focusRequester(focusRequester)
                            .onFocusChanged {
                                if (it.isFocused) {
                                    focusedItem = item
                                    focusedItemId = item.key

                                    loadNextPageIfNeeded(
                                        size = state.items.size,
                                        index = index,
                                        onLoadNextPage = onLoadNextPage,
                                    )
                                }
                            },
                    )
                }
            }

            if (state.isLoadingPage) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FilmProgressIndicator(
                        modifier = Modifier.focusable(),
                    )
                }
            }
        }
    }

    if (state.error != null) {
        GenericErrorView(
            error = state.error,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = TraktTheme.spacing.mainContentStartSpace,
                    end = TraktTheme.spacing.mainContentEndSpace,
                ),
        )
    }
}

private fun loadNextPageIfNeeded(
    size: Int,
    index: Int,
    onLoadNextPage: () -> Unit,
) {
    if (size >= PERSONAL_LIST_PAGE_LIMIT && index >= size - PERSONAL_LIST_NEXT_PAGE_OFFSET) {
        onLoadNextPage()
    }
}

@Preview(
    name = "4K",
    device = "id:tv_4k",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        PersonalListContent(
            listName = "Personal List",
            listSubtitle = {
                ListPrivacySubtitle(
                    privacy = CustomList.Privacy.Private,
                    itemCount = 42,
                )
            },
            state = PersonalListState(
//                shows = (1..20).map {
//                    PreviewData.show1.copy(ids = Ids(TraktId(it), SlugId(it.toString())))
//                }.toImmutableList(),
            ),
            onShowClick = {},
            onMovieClick = {},
            onEpisodeClick = { _, _ -> },
            onLoadNextPage = {},
            onSortingChange = {},
        )
    }
}
