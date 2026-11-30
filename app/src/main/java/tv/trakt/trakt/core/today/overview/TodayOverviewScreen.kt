package tv.trakt.trakt.core.today.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.koin.compose.viewmodel.koinViewModel
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.overview.model.TodayDayKind
import tv.trakt.trakt.core.today.overview.model.TodayGrouping
import tv.trakt.trakt.core.today.overview.model.TodayOverview
import tv.trakt.trakt.core.today.overview.model.TodayPersonGroup
import tv.trakt.trakt.core.today.overview.ui.PreviewTodayPersonGroup
import tv.trakt.trakt.core.today.overview.ui.PreviewTodayStory
import tv.trakt.trakt.core.today.overview.ui.TodayFeedEntry
import tv.trakt.trakt.core.today.overview.ui.TodayFeedSectionHeading
import tv.trakt.trakt.core.today.overview.ui.TodayForYouRow
import tv.trakt.trakt.core.today.overview.ui.TodayMostActive
import tv.trakt.trakt.core.today.overview.ui.TodayOverviewHeading
import tv.trakt.trakt.core.today.overview.ui.TodayOverviewHero
import tv.trakt.trakt.core.today.overview.ui.TodayOverviewMasthead
import tv.trakt.trakt.core.today.overview.ui.TodayPersonSheet
import tv.trakt.trakt.core.today.overview.ui.TodayPersonTile
import tv.trakt.trakt.core.today.overview.ui.TodayPlayButton
import tv.trakt.trakt.core.today.overview.ui.TodayTitleSheet
import tv.trakt.trakt.core.today.overview.ui.TodayTitleTile
import tv.trakt.trakt.helpers.SimpleScrollConnection
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

private const val GRID_COLUMNS = 2
private const val CARD_SKELETON_COUNT = 6
private const val REFRESHING_ALPHA = 0.5F

private val CardShape = RoundedCornerShape(16.dp)
private val HeroSkeletonHeight = 220.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayOverviewScreen(
    modifier: Modifier = Modifier,
    viewModel: TodayOverviewViewModel = koinViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToEpisode: (showId: TraktId, episode: Episode) -> Unit,
    onNavigateToUser: (User) -> Unit,
    onNavigateToStories: (startKey: String, day: TodayDayKind) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(
        state.navigateShow,
        state.navigateMovie,
        state.navigateEpisode,
    ) {
        state.navigateShow?.let {
            onNavigateToShow(it)
            viewModel.clearNavigation()
        }
        state.navigateMovie?.let {
            onNavigateToMovie(it)
            viewModel.clearNavigation()
        }
        state.navigateEpisode?.let {
            onNavigateToEpisode(it.first, it.second)
            viewModel.clearNavigation()
        }
    }

    var openStoryKey by remember { mutableStateOf<String?>(null) }
    var openPersonKey by remember { mutableStateOf<String?>(null) }

    TodayOverviewContent(
        state = state,
        modifier = modifier,
        onBackClick = onNavigateBack,
        onDayClick = viewModel::selectDay,
        onGroupingClick = viewModel::selectGrouping,
        onPlayClick = { onNavigateToStories(it, state.day) },
        onMediaClick = viewModel::navigateToMedia,
        onForYouClick = viewModel::navigateToForYou,
        onUserClick = onNavigateToUser,
        onTitleClick = { openStoryKey = it.key },
        onPersonClick = { openPersonKey = it.key },
    )

    TodayTitleSheet(
        story = state.overview?.titles?.firstOrNull { it.key == openStoryKey },
        onMediaClick = viewModel::navigateToMedia,
        onPlayClick = { onNavigateToStories(it.key, state.day) },
        onDismiss = { openStoryKey = null },
    )

    TodayPersonSheet(
        group = state.overview?.personGroups?.firstOrNull { it.key == openPersonKey },
        onUserClick = onNavigateToUser,
        onMediaClick = viewModel::navigateToMedia,
        onDismiss = { openPersonKey = null },
    )
}

@Composable
private fun TodayOverviewContent(
    state: TodayOverviewState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onDayClick: (TodayDayKind) -> Unit = {},
    onGroupingClick: (TodayGrouping) -> Unit = {},
    onPlayClick: (String) -> Unit = {},
    onMediaClick: (TodayMedia) -> Unit = {},
    onForYouClick: (TodayForYouItem) -> Unit = {},
    onUserClick: (User) -> Unit = {},
    onTitleClick: (TodayTitleStory) -> Unit = {},
    onPersonClick: (TodayPersonGroup) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val listScrollConnection = rememberSaveable(saver = SimpleScrollConnection.Saver) {
        SimpleScrollConnection()
    }
    val horizontalPadding = TraktTheme.spacing.mainPageHorizontalSpace
    val overview = state.overview ?: TodayOverview()
    val bodyModifier = Modifier
        .padding(horizontal = horizontalPadding)
        .alpha(if (state.isLoading && !state.isFirstLoad) REFRESHING_ALPHA else 1F)
    val playAll: (@Composable () -> Unit)? = overview.firstStoryKey?.let { key ->
        {
            TodayPlayButton(
                text = stringResource(R.string.button_text_play_all_stories),
                onClick = { onPlayClick(key) },
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary)
            .nestedScroll(listScrollConnection),
    ) {
        ScrollableBackdropImage(
            translation = listScrollConnection.resultOffset,
        )

        LazyColumn(
            state = listState,
            cacheWindow = rememberCacheWindow(0.5F),
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    .plus(TraktTheme.size.navigationBarHeight * 2),
            ),
            overscrollEffect = null,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "title") {
                TitleBar(
                    modifier = Modifier
                        .padding(horizontal = horizontalPadding)
                        .onClick(onClick = onBackClick),
                )
            }

            item(key = "masthead") {
                TodayOverviewMasthead(
                    day = state.day,
                    range = state.range,
                    summary = summary(state, overview),
                    isLoading = state.isLoading,
                    dayCounts = state.dayCounts,
                    onDayClick = onDayClick,
                    modifier = Modifier
                        .padding(horizontal = horizontalPadding)
                        .padding(top = 8.dp, bottom = TraktTheme.spacing.mainSectionVerticalSpace),
                )
            }

            if (state.isFirstLoad) {
                skeletonItems(
                    grouping = state.grouping,
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    onGroupingClick = onGroupingClick,
                )
                return@LazyColumn
            }

            overview.hero?.let { hero ->
                item(key = "hero-heading") {
                    TodayOverviewHeading(
                        text = stringResource(R.string.text_today_top_story),
                        end = playAll,
                        modifier = bodyModifier,
                    )
                }
                item(key = "hero") {
                    TodayOverviewHero(
                        story = hero,
                        isWatchedToo = hero.key in state.watchedKeys,
                        onPlayClick = { onPlayClick(hero.key) },
                        onMediaClick = onMediaClick,
                        modifier = bodyModifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = TraktTheme.spacing.mainSectionVerticalSpace),
                    )
                }
            }

            if (overview.forYou.isNotEmpty()) {
                item(key = "for-you-heading") {
                    TodayOverviewHeading(
                        text = stringResource(R.string.text_today_for_you),
                        count = overview.forYou.size,
                        end = playAll.takeIf { overview.hero == null && overview.titles.isEmpty() },
                        modifier = bodyModifier,
                    )
                }
                items(
                    items = overview.forYou,
                    key = { it.key },
                ) { item ->
                    TodayForYouRow(
                        item = item,
                        onClick = { onForYouClick(item) },
                        modifier = bodyModifier.padding(vertical = 6.dp),
                    )
                }
                item(key = "for-you-gap") {
                    Box(Modifier.height(TraktTheme.spacing.mainSectionVerticalSpace))
                }
            }

            if (overview.titles.isNotEmpty()) {
                item(key = "friends-heading") {
                    TodayOverviewHeading(
                        text = stringResource(R.string.text_today_from_friends),
                        count = when (state.grouping) {
                            TodayGrouping.Person -> overview.personGroups.size
                            else -> overview.titles.size
                        },
                        end = {
                            if (overview.hero == null) {
                                playAll?.invoke()
                            }
                            TodayGroupingDropdown(
                                value = state.grouping,
                                onChange = onGroupingClick,
                            )
                        },
                        modifier = bodyModifier.padding(bottom = 8.dp),
                    )
                }

                when (state.grouping) {
                    TodayGrouping.Time -> overview.feedSections.forEach { section ->
                        item(key = "section-${section.key}") {
                            TodayFeedSectionHeading(
                                section = section,
                                today = state.now.toLocalDate(),
                                modifier = bodyModifier.padding(top = 8.dp, bottom = 4.dp),
                            )
                        }
                        items(
                            items = section.entries,
                            key = { "feed-${it.key}" },
                        ) { entry ->
                            TodayFeedEntry(
                                entry = entry,
                                isWatchedToo = entry.media.key in state.watchedKeys,
                                onMediaClick = onMediaClick,
                                onUserClick = onUserClick,
                                modifier = bodyModifier.padding(vertical = 8.dp),
                            )
                        }
                    }

                    TodayGrouping.Title -> gridItems(
                        items = overview.titles,
                        key = { it.key },
                        modifier = bodyModifier,
                    ) { story, width ->
                        TodayTitleTile(
                            story = story,
                            isWatchedToo = story.key in state.watchedKeys,
                            width = width,
                            onClick = { onTitleClick(story) },
                        )
                    }

                    TodayGrouping.Person -> gridItems(
                        items = overview.personGroups,
                        key = { it.key },
                        modifier = bodyModifier,
                    ) { group, width ->
                        TodayPersonTile(
                            group = group,
                            isWatchedToo = group.latest?.media?.key in state.watchedKeys,
                            width = width,
                            onClick = { onPersonClick(group) },
                        )
                    }
                }
            }

            if (state.isQuiet) {
                item(key = "quiet") {
                    QuietCard(
                        onYesterdayClick = {
                            onDayClick(TodayDayKind.Yesterday)
                        },
                        modifier = bodyModifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                    )
                }
            }

            if (state.isEmpty) {
                item(key = "empty") {
                    Text(
                        text = stringResource(
                            when (state.day) {
                                TodayDayKind.Today -> R.string.text_today_empty
                                else -> R.string.text_today_empty_day
                            },
                        ),
                        style = TraktTheme.typography.paragraphSmall,
                        color = TraktTheme.colors.textSecondary,
                        modifier = bodyModifier,
                    )
                }
            }

            if (overview.mostActive.isNotEmpty()) {
                item(key = "most-active-heading") {
                    TodayOverviewHeading(
                        text = stringResource(R.string.text_today_most_active),
                        modifier = bodyModifier.padding(
                            top = TraktTheme.spacing.mainSectionVerticalSpace,
                            bottom = 8.dp,
                        ),
                    )
                }
                item(key = "most-active") {
                    TodayMostActive(
                        groups = overview.mostActive,
                        onClick = onPersonClick,
                        modifier = bodyModifier,
                    )
                }
            }
        }
    }
}

private fun <T> LazyListScope.gridItems(
    items: List<T>,
    key: (T) -> String,
    modifier: Modifier,
    content: @Composable (T, Dp) -> Unit,
) {
    items(
        items = items.chunked(GRID_COLUMNS),
        key = { row -> row.joinToString(separator = "|", transform = key) },
    ) { row ->
        BoxWithConstraints(modifier = modifier.padding(vertical = 8.dp)) {
            val gap = TraktTheme.spacing.mainGridHorizontalSpace
            val width = (maxWidth - gap * (GRID_COLUMNS - 1)) / GRID_COLUMNS

            Row(horizontalArrangement = spacedBy(gap)) {
                row.forEach { content(it, width) }
            }
        }
    }
}

private fun LazyListScope.skeletonItems(
    grouping: TodayGrouping,
    modifier: Modifier,
    onGroupingClick: (TodayGrouping) -> Unit,
) {
    item(key = "skeleton-hero") {
        Column(
            verticalArrangement = spacedBy(8.dp),
            modifier = modifier.padding(bottom = TraktTheme.spacing.mainSectionVerticalSpace),
        ) {
            TodayOverviewHeading(text = stringResource(R.string.text_today_top_story))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HeroSkeletonHeight)
                    .background(TraktTheme.colors.skeletonContainer, CardShape),
            )
        }
    }
    item(key = "skeleton-friends-heading") {
        TodayOverviewHeading(
            text = stringResource(R.string.text_today_from_friends),
            end = {
                TodayGroupingDropdown(
                    value = grouping,
                    onChange = onGroupingClick,
                )
            },
            modifier = modifier.padding(bottom = 8.dp),
        )
    }
    gridItems(
        items = (0 until CARD_SKELETON_COUNT).map { it.toString() },
        key = { "skeleton-card-$it" },
        modifier = modifier,
    ) { _, width ->
        VerticalMediaSkeletonCard(
            width = width,
            secondaryChip = true,
        )
    }
}

@Composable
private fun TitleBar(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(TraktTheme.size.titleBarHeight),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back_arrow),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
        )
        Text(
            text = stringResource(R.string.page_title_today),
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.heading5,
        )
    }
}

@Composable
private fun TodayGroupingDropdown(
    value: TodayGrouping,
    onChange: (TodayGrouping) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(4.dp),
            modifier = Modifier
                .background(TraktTheme.colors.chipContainer, RoundedCornerShape(50))
                .onClick { expanded = true }
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Text(
                text = groupingName(value),
                style = TraktTheme.typography.buttonTertiary,
                color = TraktTheme.colors.chipContent,
                maxLines = 1,
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down_small),
                contentDescription = null,
                tint = TraktTheme.colors.chipContent,
                modifier = Modifier.size(14.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = TraktTheme.colors.dialogContainer,
            shape = RoundedCornerShape(12.dp),
        ) {
            TodayGrouping.entries.forEach { grouping ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = groupingName(grouping),
                            style = TraktTheme.typography.buttonTertiary,
                            color = when (grouping) {
                                value -> TraktTheme.colors.accent
                                else -> TraktTheme.colors.textPrimary
                            },
                        )
                    },
                    onClick = {
                        expanded = false
                        onChange(grouping)
                    },
                )
            }
        }
    }
}

@Composable
private fun groupingName(grouping: TodayGrouping): String {
    return stringResource(
        when (grouping) {
            TodayGrouping.Title -> R.string.option_text_today_by_title
            TodayGrouping.Person -> R.string.option_text_today_by_person
            TodayGrouping.Time -> R.string.option_text_today_by_time
        },
    )
}

@Composable
private fun QuietCard(
    onYesterdayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier
            .background(TraktTheme.colors.panelCardContainer, CardShape)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.text_today_caught_up),
            style = TraktTheme.typography.paragraphSmall,
            color = TraktTheme.colors.textSecondary,
        )
        PrimaryButton(
            text = stringResource(R.string.button_text_today_see_yesterday),
            height = 36.dp,
            textStyle = TraktTheme.typography.buttonTertiary,
            onClick = onYesterdayClick,
        )
    }
}

@Composable
private fun summary(
    state: TodayOverviewState,
    overview: TodayOverview,
): String? {
    if (state.isLoading || overview.actionCount == 0) return null

    val activities = when (overview.actionCount) {
        1 -> stringResource(R.string.text_today_activities_one)
        else -> stringResource(R.string.text_today_activities_other, overview.actionCount)
    }
    val people = when (val count = overview.personGroups.size) {
        1 -> stringResource(R.string.text_today_people_one)
        else -> stringResource(R.string.text_today_people_other, count)
    }

    return stringResource(R.string.text_today_summary, activities, people)
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        TodayOverviewContent(
            state = TodayOverviewState(
                overview = TodayOverview(
                    titles = persistentListOf(PreviewTodayStory),
                    firstStoryKey = PreviewTodayStory.key,
                    hero = PreviewTodayStory,
                    actionCount = 1,
                    personGroups = persistentListOf(PreviewTodayPersonGroup),
                    mostActive = persistentListOf(PreviewTodayPersonGroup),
                ),
                dayCounts = persistentMapOf(),
                loading = LoadingState.Done,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun LoadingPreview() {
    TraktThemePreview {
        TodayOverviewContent(
            state = TodayOverviewState(loading = LoadingState.Loading),
        )
    }
}
