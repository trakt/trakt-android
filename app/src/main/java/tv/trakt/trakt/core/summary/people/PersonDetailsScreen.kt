@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.people

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.TopCenter
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.serialization.json.Json
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.capitalize
import tv.trakt.trakt.common.helpers.extensions.mediumDateFormat
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.toMarkdownText
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Movie
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.SocialIds
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.awards.AwardMedia
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.common.ui.theme.colors.Shade900
import tv.trakt.trakt.core.applinks.rememberAppLinkUriHandler
import tv.trakt.trakt.core.filters.GlobalFiltersSheet
import tv.trakt.trakt.core.filters.navigation.GlobalFiltersOptions
import tv.trakt.trakt.core.movies.ui.context.sheet.MovieContextSheet
import tv.trakt.trakt.core.people.follow.ui.FollowPersonMessages
import tv.trakt.trakt.core.people.follow.ui.FollowPersonTag
import tv.trakt.trakt.core.people.follow.ui.FollowPersonTagSkeleton
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.core.shows.ui.context.sheet.ShowContextSheet
import tv.trakt.trakt.core.summary.awards.AwardsSheet
import tv.trakt.trakt.core.summary.awards.AwardsState
import tv.trakt.trakt.core.summary.awards.AwardsViewModel
import tv.trakt.trakt.core.summary.awards.model.AwardBadge
import tv.trakt.trakt.core.summary.awards.ui.PersonAwardsTimelineView
import tv.trakt.trakt.core.summary.awards.ui.awardsBadgeTitle
import tv.trakt.trakt.core.summary.awards.ui.personAwardsBadgeLabel
import tv.trakt.trakt.core.summary.people.all.AllPersonCreditsDestination
import tv.trakt.trakt.core.summary.people.episodes.PersonEpisodesSheet
import tv.trakt.trakt.core.summary.people.episodes.PersonEpisodesTarget
import tv.trakt.trakt.core.summary.people.helpers.showEpisodesCount
import tv.trakt.trakt.core.summary.people.model.PersonCreditsSection
import tv.trakt.trakt.core.summary.people.model.PersonLinkType
import tv.trakt.trakt.core.summary.people.ui.HistoryCreditsList
import tv.trakt.trakt.core.summary.people.ui.MoviesCreditsList
import tv.trakt.trakt.core.summary.people.ui.PersonDetailsErrorView
import tv.trakt.trakt.core.summary.people.ui.PersonDetailsSkeleton
import tv.trakt.trakt.core.summary.people.ui.PersonOverviewSkeleton
import tv.trakt.trakt.core.summary.people.ui.ShowsCreditsList
import tv.trakt.trakt.core.summary.ui.DetailsBackground
import tv.trakt.trakt.core.summary.ui.header.PersonDetailsHeader
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.MediaFilterIcon
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme
import java.util.Locale

private val FactsLineSpacing = 16.dp
internal const val OVERVIEW_COLLAPSED_LINES = 6
private val FactIconSize = 14.dp

@Composable
internal fun PersonDetailsScreen(
    modifier: Modifier = Modifier,
    viewModel: PersonDetailsViewModel,
    awardsViewModel: AwardsViewModel,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateToAllCredits: (AllPersonCreditsDestination) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val awardsState by awardsViewModel.state.collectAsStateWithLifecycle()

    var contextShowSheet by remember { mutableStateOf<Show?>(null) }
    var episodesTarget by remember { mutableStateOf<PersonEpisodesTarget?>(null) }
    var contextMovieSheet by remember { mutableStateOf<Movie?>(null) }
    var filtersSheet by remember { mutableStateOf(false) }
    var awardsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(
        state.navigateShow,
        state.navigateMovie,
    ) {
        state.navigateShow?.let {
            viewModel.clearNavigation()
            when {
                viewModel.isCurrentMediaId(it) -> onNavigateBack()
                else -> onNavigateToShow(it)
            }
        }
        state.navigateMovie?.let {
            viewModel.clearNavigation()
            when {
                viewModel.isCurrentMediaId(it) -> onNavigateBack()
                else -> onNavigateToMovie(it)
            }
        }
    }

    FollowPersonMessages(viewModel.followMessages)

    PersonDetailsContent(
        state = state,
        awardsState = awardsState,
        modifier = modifier,
        onFollowClick = viewModel::setFollowed,
        onAwardsClick = { source ->
            awardsViewModel.onOpen(source)
            awardsSheet = true
        },
        onAwardMediaClick = { media ->
            when (media.type) {
                MediaType.Show -> onNavigateToShow(media.id)
                else -> onNavigateToMovie(media.id)
            }
        },
        onShowClick = {
            when {
                viewModel.isCurrentMediaId(it.ids.trakt) -> onNavigateBack()
                else -> viewModel.navigateToShow(it)
            }
        },
        onMovieClick = {
            when {
                viewModel.isCurrentMediaId(it.ids.trakt) -> onNavigateBack()
                else -> viewModel.navigateToMovie(it)
            }
        },
        onShowLongClick = {
            contextShowSheet = it
        },
        onShowEpisodesClick = { show, position ->
            state.personDetails?.let {
                episodesTarget = PersonEpisodesTarget(
                    personId = it.ids.trakt,
                    show = show,
                    position = position,
                    episodesCount = state.personShowCredits?.get(position)
                        ?.showEpisodesCount(show.ids.trakt),
                )
            }
        },
        onMovieLongClick = {
            contextMovieSheet = it
        },
        onShowLinkClick = viewModel::navigateToShow,
        onMovieLinkClick = viewModel::navigateToMovie,
        onBackClick = onNavigateBack,
        onLinkClick = viewModel::logLink,
        onEpisodeCountReveal = viewModel::logEpisodeCountReveal,
        onFiltersClick = {
            filtersSheet = true
        },
        onMoreClick = { section, position ->
            val person = state.personDetails ?: return@PersonDetailsContent
            onNavigateToAllCredits(
                AllPersonCreditsDestination(
                    personId = person.ids.trakt.value,
                    section = section,
                    position = position,
                    filterJson = Json.encodeToString(state.filter),
                ),
            )
        },
    )

    ShowContextSheet(
        onListClick = onNavigateToList,
        shareSource = "credits-menu",
        show = contextShowSheet,
        onListEpisodesClick = { show ->
            state.personDetails?.let {
                episodesTarget = PersonEpisodesTarget(
                    personId = it.ids.trakt,
                    show = show,
                    episodesCount = state.personShowCredits?.values?.flatten()
                        ?.showEpisodesCount(show.ids.trakt),
                )
            }
        },
        onDismiss = {
            contextShowSheet = null
        },
    )

    PersonEpisodesSheet(
        target = episodesTarget,
        onDismiss = { episodesTarget = null },
    )

    MovieContextSheet(
        onListClick = onNavigateToList,
        shareSource = "credits-menu",
        movie = contextMovieSheet,
        onDismiss = {
            contextMovieSheet = null
        },
    )

    AwardsSheet(
        active = awardsSheet,
        groups = awardsState.decades,
        mediaTitle = state.personDetails?.name.orEmpty(),
        onPersonClick = {},
        onMediaClick = { media ->
            when (media.type) {
                MediaType.Show -> onNavigateToShow(media.id)
                else -> onNavigateToMovie(media.id)
            }
        },
        onDismiss = { awardsSheet = false },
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
}

@Composable
internal fun PersonDetailsContent(
    state: PersonDetailsState,
    modifier: Modifier = Modifier,
    awardsState: AwardsState = AwardsState(),
    onAwardsClick: ((String) -> Unit)? = null,
    onAwardMediaClick: ((AwardMedia) -> Unit)? = null,
    onShowClick: ((Show) -> Unit)? = null,
    onShowLongClick: ((Show) -> Unit)? = null,
    onShowEpisodesClick: ((Show, String?) -> Unit)? = null,
    onMovieClick: ((Movie) -> Unit)? = null,
    onMovieLongClick: ((Movie) -> Unit)? = null,
    onShowLinkClick: ((SlugId) -> Unit)? = null,
    onMovieLinkClick: ((SlugId) -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onLinkClick: ((PersonLinkType) -> Unit)? = null,
    onEpisodeCountReveal: (() -> Unit)? = null,
    onFiltersClick: (() -> Unit)? = null,
    onMoreClick: ((PersonCreditsSection, String?) -> Unit)? = null,
    onFollowClick: (followed: Boolean) -> Unit = {},
) {
    val openShare = LocalOpenShare.current

    val listState = rememberLazyListState()

    val sectionPadding = PaddingValues(
        horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
    )

    val contentPadding = PaddingValues(
        top = WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding()
            .plus(16.dp),
        bottom = WindowInsets.navigationBars.asPaddingValues()
            .calculateBottomPadding()
            .plus(TraktTheme.size.navigationBarHeight * 2),
    )

    Box(
        contentAlignment = TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        DetailsBackground(
            imageUrl = state.personBackdropUrl,
            scrollState = listState,
            color = TraktTheme.colors.backgroundPrimary,
        )

        if (state.personDetails == null) {
            when {
                state.error != null -> {
                    PersonDetailsErrorView(
                        error = state.error,
                        onBackClick = onBackClick ?: {},
                        modifier = Modifier.padding(contentPadding),
                    )
                }

                state.loadingDetails.isLoading -> {
                    PersonDetailsSkeleton(
                        onBackClick = onBackClick ?: {},
                        sectionPadding = sectionPadding,
                        contentPadding = contentPadding,
                    )
                }
            }
        }

        state.personDetails?.let { person ->
            LazyColumn(
                state = listState,
                cacheWindow = rememberCacheWindow(1F),
                verticalArrangement = spacedBy(0.dp),
                contentPadding = contentPadding,
                overscrollEffect = null,
            ) {
                item {
                    PersonDetailsHeader(
                        person = person,
                        loading = state.loadingDetails.isLoading && person.ids.imdb == null,
                        onShareClick = {
                            openShare(person.toShareTarget(source = "person"))
                        },
                        onLinkClick = onLinkClick,
                        topRightContent = onFiltersClick?.let { onClick ->
                            {
                                MediaFilterIcon(
                                    active = state.filter.isActive,
                                    onClick = onClick,
                                )
                            }
                        },
                        onBackClick = onBackClick ?: {},
                        followContent = when {
                            state.followEnabled -> {
                                @Composable {
                                    if (state.isFollowSkeletonVisible) {
                                        FollowPersonTagSkeleton(followed = state.isFollowed)
                                    } else if (person.followable == true) {
                                        FollowPersonTag(
                                            followed = state.isFollowed,
                                            loading = state.isFollowLoading,
                                            onFollowClick = onFollowClick,
                                        )
                                    }
                                }
                            }
                            else -> {
                                null
                            }
                        },
                    )
                }

                item {
                    DetailsRow(
                        person = person,
                        awardsBadge = awardsState.badge.takeIf { awardsState.visible },
                        onAwardsClick = { onAwardsClick?.invoke(AwardsViewModel.SOURCE_CHIP) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = 12.dp,
                                bottom = 18.dp,
                            ),
                    )
                }

                item {
                    Crossfade(
                        targetState = state.loadingDetails.isLoading && person.biography.isNullOrBlank(),
                        animationSpec = tween(200),
                    ) { isLoading ->
                        if (isLoading) {
                            PersonOverviewSkeleton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(sectionPadding),
                            )
                        } else {
                            DetailsOverview(
                                overview = person.biography,
                                onShowLinkClick = onShowLinkClick,
                                onMovieLinkClick = onMovieLinkClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(sectionPadding),
                            )
                        }
                    }
                }

                item {
                    val topGroup = awardsState.groups.firstOrNull()
                    AnimatedVisibility(
                        visible = awardsState.visible && topGroup != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        if (topGroup != null) {
                            PersonAwardsTimelineView(
                                entries = awardsState.entries,
                                topGroup = topGroup,
                                careerStart = state.careerStart,
                                nowYear = nowLocalDay().year,
                                onMoreClick = { onAwardsClick?.invoke(AwardsViewModel.SOURCE_TIMELINE) },
                                onMediaClick = { onAwardMediaClick?.invoke(it) },
                                headerPadding = sectionPadding,
                                cardPadding = sectionPadding,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp),
                            )
                        }
                    }
                }

                item {
                    AnimatedVisibility(
                        visible = state.loadingShowCredits != Idle && state.filter.mode != MediaMode.Movies,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        ShowsCreditsList(
                            loading = state.loadingShowCredits,
                            error = state.showCreditsError,
                            person = state.personDetails,
                            preferredFilter = state.preferredCreditsFilter,
                            listItems = (state.personShowCredits ?: emptyMap()).toImmutableMap(),
                            userCollection = state.collection,
                            spoilersHidden = state.spoilersHidden,
                            sectionPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onEpisodeCountReveal = { onEpisodeCountReveal?.invoke() },
                            onClick = onShowClick,
                            onLongClick = onShowLongClick,
                            onEpisodesClick = onShowEpisodesClick,
                            onMoreClick = { onMoreClick?.invoke(PersonCreditsSection.Shows, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                        )
                    }
                }

                item {
                    AnimatedVisibility(
                        visible = state.loadingMovieCredits != Idle && state.filter.mode != MediaMode.Shows,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        MoviesCreditsList(
                            loading = state.loadingMovieCredits,
                            error = state.movieCreditsError,
                            person = state.personDetails,
                            preferredFilter = state.preferredCreditsFilter,
                            listItems = (state.personMovieCredits ?: emptyMap()).toImmutableMap(),
                            userCollection = state.collection,
                            sectionPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onClick = onMovieClick,
                            onLongClick = onMovieLongClick,
                            onMoreClick = { onMoreClick?.invoke(PersonCreditsSection.Movies, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp),
                        )
                    }
                }

                if (state.user != null) {
                    item {
                        AnimatedVisibility(
                            visible = state.loadingCredits != Idle,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            HistoryCreditsList(
                                loading = state.loadingCredits,
                                personShowCredits = when (state.filter.mode) {
                                    MediaMode.Movies -> persistentMapOf()
                                    MediaMode.Media, MediaMode.Shows -> state.personShowCredits
                                },
                                personMovieCredits = when (state.filter.mode) {
                                    MediaMode.Shows -> persistentMapOf()
                                    MediaMode.Media, MediaMode.Movies -> state.personMovieCredits
                                },
                                userCollection = state.collection,
                                sectionPadding = sectionPadding,
                                contentPadding = sectionPadding,
                                onShowClick = onShowClick,
                                onMovieClick = onMovieClick,
                                onShowLongClick = onShowLongClick,
                                onMovieLongClick = onMovieLongClick,
                                onMoreClick = { onMoreClick?.invoke(PersonCreditsSection.History, null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 32.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsRow(
    modifier: Modifier = Modifier,
    person: Person? = null,
    awardsBadge: AwardBadge? = null,
    onAwardsClick: () -> Unit = {},
) {
    val dateFormat = mediumDateFormat()
    val age = remember(person) { person?.ageInYears(nowLocalDay()) }

    val trailingFact = when (val death = person?.death) {
        null -> {
            PersonFact(
                label = stringResource(R.string.header_age),
                value = age?.toString() ?: "-",
            )
        }

        else -> {
            PersonFact(
                label = stringResource(R.string.header_date_of_death),
                value = death.format(dateFormat).capitalize().let {
                    when (age) {
                        null -> it
                        else -> "$it ($age)"
                    }
                },
            )
        }
    }

    val heightFact = person?.heightCm?.let { heightCm ->
        PersonFact(
            label = stringResource(R.string.header_height),
            value = formatHeight(heightCm),
        )
    }

    val facts = listOfNotNull(
        heightFact,
        PersonFact(
            label = stringResource(R.string.header_birthday),
            value = person?.birthday?.format(dateFormat)?.capitalize() ?: "N/A",
        ),
        trailingFact,
        awardsBadge?.let {
            PersonFact(
                label = awardsBadgeTitle(it),
                value = personAwardsBadgeLabel(it),
                icon = R.drawable.ic_laurel,
                iconTint = when {
                    it.wins > 0 -> TraktTheme.colors.awardWinner
                    else -> TraktTheme.colors.textSecondary
                },
                onClick = onAwardsClick,
            )
        },
    )

    DividedCenteredFlowRow(
        gap = if (heightFact != null) 18.dp else 24.dp,
        modifier = modifier,
    ) {
        facts.forEachIndexed { index, fact ->
            if (index > 0) {
                Spacer(
                    modifier = Modifier
                        .width(1.dp)
                        .height(42.dp)
                        .background(Shade900),
                )
            }

            PersonFactColumn(
                fact = fact,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.onClick(
                    enabled = fact.onClick != null,
                    onClick = { fact.onClick?.invoke() },
                ),
            )
        }
    }
}

@Composable
private fun DividedCenteredFlowRow(
    gap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val lineGapPx = FactsLineSpacing.roundToPx()
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val facts = placeables.filterIndexed { index, _ -> index % 2 == 0 }
        val dividers = placeables.filterIndexed { index, _ -> index % 2 == 1 }

        val lines = facts.indices.fold(mutableListOf<MutableList<Int>>()) { lines, index ->
            val line = lines.lastOrNull()
            val nextWidth = line?.let {
                lineWidth(it, facts, dividers, gapPx) + gapPx * 2 + dividers[index - 1].width +
                    facts[index].width
            }
            when {
                line == null || nextWidth == null || nextWidth > constraints.maxWidth -> lines.add(mutableListOf(index))
                else -> line.add(index)
            }
            lines
        }
        val heights = lines.map { line -> line.maxOf { facts[it].height } }
        val totalHeight = heights.sum() + lineGapPx * (lines.size - 1).coerceAtLeast(0)

        layout(constraints.maxWidth, totalHeight) {
            var y = 0
            lines.forEachIndexed { lineIndex, line ->
                val height = heights[lineIndex]
                var x = (constraints.maxWidth - lineWidth(line, facts, dividers, gapPx)) / 2
                line.forEachIndexed { position, index ->
                    if (position > 0) {
                        val divider = dividers[index - 1]
                        x += gapPx
                        divider.placeRelative(x, y + (height - divider.height) / 2)
                        x += divider.width + gapPx
                    }
                    facts[index].placeRelative(x, y + (height - facts[index].height) / 2)
                    x += facts[index].width
                }
                y += height + lineGapPx
            }
        }
    }
}

private fun lineWidth(
    line: List<Int>,
    facts: List<Placeable>,
    dividers: List<Placeable>,
    gapPx: Int,
): Int {
    return line.sumOf { facts[it].width } +
        line.drop(1).sumOf { dividers[it - 1].width + gapPx * 2 }
}

private fun formatHeight(heightCm: Float): String {
    return String.format(Locale.US, "%.2f m", heightCm / 100)
}

@Composable
private fun PersonFactColumn(
    fact: PersonFact,
    horizontalAlignment: Alignment.Horizontal,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = horizontalAlignment,
        modifier = modifier,
    ) {
        Text(
            text = fact.label.uppercase(),
            style = TraktTheme.typography.meta,
            color = TraktTheme.colors.textSecondary,
        )
        Row(
            horizontalArrangement = spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (fact.icon != null) {
                Icon(
                    painter = painterResource(fact.icon),
                    contentDescription = null,
                    tint = fact.iconTint,
                    modifier = Modifier.size(FactIconSize),
                )
            }
            Text(
                text = fact.value,
                style = TraktTheme.typography.paragraphSmall,
                color = TraktTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = Ellipsis,
            )
        }
    }
}

private data class PersonFact(
    val label: String,
    val value: String,
    @DrawableRes val icon: Int? = null,
    val iconTint: Color = Color.Unspecified,
    val onClick: (() -> Unit)? = null,
)

@Composable
private fun DetailsOverview(
    modifier: Modifier = Modifier,
    overview: String? = null,
    onShowLinkClick: ((SlugId) -> Unit)? = null,
    onMovieLinkClick: ((SlugId) -> Unit)? = null,
) {
    var isCollapsed by remember { mutableStateOf(true) }

    val linkUriHandler = rememberAppLinkUriHandler(
        onShowClick = onShowLinkClick,
        onMovieClick = onMovieLinkClick,
    )
    val placeholder = stringResource(R.string.text_overview_placeholder)
    val linkColor = TraktTheme.colors.textPrimary

    CompositionLocalProvider(LocalUriHandler provides linkUriHandler) {
        Text(
            text = remember(overview, placeholder, linkColor) {
                when {
                    overview.isNullOrBlank() -> AnnotatedString(placeholder)
                    else -> overview.toMarkdownText(linkColor)
                }
            },
            style = TraktTheme.typography.paragraphSmall.copy(
                lineHeight = 1.3.em,
            ),
            color = TraktTheme.colors.textSecondary,
            maxLines = if (isCollapsed) OVERVIEW_COLLAPSED_LINES else Int.MAX_VALUE,
            textAlign = TextAlign.Start,
            overflow = Ellipsis,
            modifier = modifier
                .onClick {
                    isCollapsed = !isCollapsed
                },
        )
    }
}

@Composable
internal fun ListLoadingView(
    visible: Boolean = true,
    contentPadding: PaddingValues,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(space = TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        userScrollEnabled = false,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (visible) 1F else 0F),
    ) {
        items(count = 12) {
            VerticalMediaSkeletonCard(
                chip = true,
                secondaryChip = true,
                chipRatio = 0.66F,
                secondaryChipRatio = 0.5F,
                chipSpacing = 8.dp,
            )
        }
    }
}

@Composable
internal fun ListEmptyView(contentPadding: PaddingValues) {
    Text(
        text = stringResource(R.string.list_placeholder_empty),
        color = TraktTheme.colors.textSecondary,
        style = TraktTheme.typography.heading6,
        modifier = Modifier.padding(contentPadding),
    )
}

private val PreviewFollowState = PersonDetailsState(
    personDetails = PreviewData.person1.copy(
        followable = true,
        biography = "Known for **The Matrix** and [John Wick](https://app.trakt.tv/movies/john-wick-2014).",
        socialIds = SocialIds(
            twitter = "johndoe",
            facebook = "johndoe",
            instagram = "johndoe",
            wikipedia = "John_Doe",
            tiktok = "johndoe",
            youtube = "UC1234567890",
            wikidata = "Q1234567",
            wikipediaLanguage = "de",
        ),
    ),
    loadingDetails = Done,
    followEnabled = true,
    loadingFollowed = Done,
)

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        PersonDetailsContent(state = PreviewFollowState)
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewFollowing() {
    TraktThemePreview {
        PersonDetailsContent(
            state = PreviewFollowState.copy(
                followedIds = persistentSetOf(PreviewData.person1.ids.trakt),
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewFollowSending() {
    TraktThemePreview {
        PersonDetailsContent(
            state = PreviewFollowState.copy(
                followPendingIds = persistentSetOf(PreviewData.person1.ids.trakt),
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewFollowSkeleton() {
    TraktThemePreview {
        PersonDetailsContent(
            state = PreviewFollowState.copy(
                loadingFollowed = LoadingState.Loading,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewDeceased() {
    TraktThemePreview {
        PersonDetailsContent(
            state = PersonDetailsState(
                personDetails = PreviewData.deceasedPerson,
                loadingDetails = Done,
            ),
        )
    }
}
