@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.summary.people.all

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.core.filters.GlobalFiltersSheet
import tv.trakt.trakt.core.filters.navigation.GlobalFiltersOptions
import tv.trakt.trakt.core.movies.ui.context.sheet.MovieContextSheet
import tv.trakt.trakt.core.shows.ui.context.sheet.ShowContextSheet
import tv.trakt.trakt.core.summary.people.all.views.AllPersonCreditView
import tv.trakt.trakt.core.summary.people.episodes.PersonEpisodesSheet
import tv.trakt.trakt.core.summary.people.episodes.PersonEpisodesTarget
import tv.trakt.trakt.core.summary.people.helpers.showEpisodesCount
import tv.trakt.trakt.core.summary.people.model.PersonCreditItem
import tv.trakt.trakt.core.summary.people.model.PersonCreditsSection
import tv.trakt.trakt.core.summary.people.ui.CreditsPositionFilters
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.MediaFilterIcon
import tv.trakt.trakt.ui.components.MediaModeFilters
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.mediacards.skeletons.PanelMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

private const val SKELETON_ITEMS = 12

@Composable
internal fun AllPersonCreditsScreen(
    modifier: Modifier = Modifier,
    viewModel: AllPersonCreditsViewModel = koinViewModel(),
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var contextShowSheet by remember { mutableStateOf<Show?>(null) }
    var episodesTarget by remember { mutableStateOf<PersonEpisodesTarget?>(null) }
    var contextMovieSheet by remember { mutableStateOf<Movie?>(null) }
    var filtersSheet by remember { mutableStateOf(false) }

    LaunchedEffect(
        state.navigateShow,
        state.navigateMovie,
    ) {
        state.navigateShow?.let {
            viewModel.clearNavigation()
            onNavigateToShow(it)
        }
        state.navigateMovie?.let {
            viewModel.clearNavigation()
            onNavigateToMovie(it)
        }
    }

    AllPersonCreditsContent(
        state = state,
        modifier = modifier,
        onBackClick = onNavigateBack,
        onModeClick = viewModel::setMode,
        onPositionClick = viewModel::setPosition,
        onShowClick = viewModel::navigateToShow,
        onMovieClick = viewModel::navigateToMovie,
        onShowLongClick = { contextShowSheet = it },
        onMovieLongClick = { contextMovieSheet = it },
        onFiltersClick = { filtersSheet = true },
    )

    GlobalFiltersSheet(
        active = filtersSheet,
        options = GlobalFiltersOptions(
            global = false,
            initial = state.filter,
        ),
        onUpdate = viewModel::setFilter,
        onDismiss = {
            filtersSheet = false
        },
    )

    PersonEpisodesSheet(
        target = episodesTarget,
        onDismiss = { episodesTarget = null },
    )

    ShowContextSheet(
        onListClick = onNavigateToList,
        shareSource = "credits-menu",
        show = contextShowSheet,
        onListEpisodesClick = { show ->
            state.person?.let {
                episodesTarget = PersonEpisodesTarget(
                    personId = it.ids.trakt,
                    show = show,
                    episodesCount = state.items.showEpisodesCount(show.ids.trakt),
                )
            }
        },
        onDismiss = { contextShowSheet = null },
    )

    MovieContextSheet(
        onListClick = onNavigateToList,
        shareSource = "credits-menu",
        movie = contextMovieSheet,
        onDismiss = { contextMovieSheet = null },
    )
}

@Composable
internal fun AllPersonCreditsContent(
    state: AllPersonCreditsState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onModeClick: (MediaMode) -> Unit = {},
    onPositionClick: (String) -> Unit = {},
    onShowClick: (Show) -> Unit = {},
    onMovieClick: (Movie) -> Unit = {},
    onShowLongClick: (Show) -> Unit = {},
    onMovieLongClick: (Movie) -> Unit = {},
    onFiltersClick: () -> Unit = {},
) {
    val listState = rememberLazyListState()

    val itemPadding = Modifier.padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)

    val contentPadding = PaddingValues(
        top = WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding()
            .plus(3.dp),
        bottom = WindowInsets.navigationBars.asPaddingValues()
            .calculateBottomPadding()
            .plus(TraktTheme.size.navigationBarHeight * 2),
    )

    LaunchedEffect(state.mode, state.selectedPosition) {
        listState.scrollToItem(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        ScrollableBackdropImage(
            scrollState = listState,
        )

        LazyColumn(
            state = listState,
            verticalArrangement = spacedBy(TraktTheme.spacing.mainListVerticalSpace),
            contentPadding = contentPadding,
            overscrollEffect = null,
        ) {
            headerContent(
                state = state,
                onBackClick = onBackClick,
                onModeClick = onModeClick,
                onPositionClick = onPositionClick,
                onFiltersClick = onFiltersClick,
            )

            when {
                state.loading.isLoading && state.items.isEmpty() -> {
                    items(count = SKELETON_ITEMS) {
                        PanelMediaSkeletonCard(modifier = itemPadding)
                    }
                }

                state.loading.isDone && state.items.isEmpty() && state.error != null -> {
                    item {
                        ContentErrorView(
                            error = state.error,
                            modifier = itemPadding,
                        )
                    }
                }

                state.loading.isDone && state.items.isEmpty() -> {
                    item {
                        ContentEmptyView(
                            state = state,
                            modifier = itemPadding,
                        )
                    }
                }

                else -> {
                    items(
                        items = state.items,
                        key = { it.key },
                    ) { item ->
                        AllPersonCreditView(
                            item = item,
                            userCollection = state.collection,
                            mediaIcon = state.mode == MediaMode.Media,
                            onShowClick = onShowClick,
                            onShowLongClick = onShowLongClick,
                            onMovieClick = onMovieClick,
                            onMovieLongClick = onMovieLongClick,
                            modifier = itemPadding.animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.headerContent(
    state: AllPersonCreditsState,
    onBackClick: () -> Unit,
    onModeClick: (MediaMode) -> Unit,
    onPositionClick: (String) -> Unit,
    onFiltersClick: () -> Unit,
) {
    item {
        Column(
            modifier = Modifier
                .padding(
                    bottom = 4.dp,
                ),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace),
            ) {
                TitleBar(
                    title = state.person?.name ?: "",
                    subtitle = subtitleRes(state)?.let { stringResource(it) },
                    modifier = Modifier
                        .weight(1F, fill = false)
                        .onClick { onBackClick() },
                )

                MediaFilterIcon(
                    active = state.filter.isActive,
                    enabled = !state.loading.isLoading,
                    onClick = onFiltersClick,
                )
            }

            val modeFiltersVisible = state.section.isHistory
            val positionFiltersVisible = state.positions.size > 1

            if (modeFiltersVisible || positionFiltersVisible) {
                Column(
                    verticalArrangement = spacedBy(10.dp),
                    modifier = Modifier.padding(top = 5.dp),
                ) {
                    if (modeFiltersVisible) {
                        MediaModeFilters(
                            selected = state.mode,
                            height = 32.dp,
                            paddingHorizontal = PaddingValues(
                                horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
                            ),
                            onClick = onModeClick,
                        )
                    }

                    if (positionFiltersVisible) {
                        CreditsPositionFilters(
                            filters = state.positions,
                            selected = state.selectedPosition,
                            paddingVertical = PaddingValues(),
                            height = 32.dp,
                            onSelected = onPositionClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleBar(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier
            .height(TraktTheme.size.titleBarHeight)
            .graphicsLayer {
                translationX = -4.dp.toPx()
            },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back_arrow),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
        )
        TraktHeader(
            title = title,
            subtitle = subtitle,
        )
    }
}

@Composable
private fun ContentEmptyView(
    state: AllPersonCreditsState,
    modifier: Modifier = Modifier,
) {
    Text(
        text = when {
            state.section.isHistory -> {
                stringResource(
                    R.string.list_placeholder_from_my_history,
                    state.person?.name ?: "",
                )
            }
            else -> {
                stringResource(R.string.list_placeholder_empty)
            }
        },
        color = TraktTheme.colors.textSecondary,
        style = TraktTheme.typography.heading6,
        modifier = modifier,
    )
}

@Composable
private fun ContentErrorView(
    error: Exception,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "${stringResource(R.string.error_text_unexpected_error_short)}\n\n$error",
        color = TraktTheme.colors.textSecondary,
        style = TraktTheme.typography.meta,
        maxLines = 10,
        modifier = modifier,
    )
}

@StringRes
private fun subtitleRes(state: AllPersonCreditsState): Int? {
    if (state.section.isHistory) return R.string.list_title_from_my_history

    return when (state.mode) {
        MediaMode.Shows -> R.string.list_title_show_credits
        MediaMode.Movies -> R.string.list_title_movie_credits
        MediaMode.Media -> null
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        AllPersonCreditsContent(
            state = AllPersonCreditsState(
                section = PersonCreditsSection.Movies,
                mode = MediaMode.Movies,
                person = PreviewData.person1,
                positions = persistentListOf("acting", "directing"),
                selectedPosition = "acting",
                items = persistentListOf(
                    PersonCreditItem.MovieItem(
                        movie = PreviewData.movie1,
                        credit = "Neo",
                    ),
                ),
                loading = LoadingState.Done,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun HistoryEmptyPreview() {
    TraktThemePreview {
        AllPersonCreditsContent(
            state = AllPersonCreditsState(
                section = PersonCreditsSection.History,
                person = PreviewData.person1,
                loading = LoadingState.Done,
            ),
        )
    }
}
