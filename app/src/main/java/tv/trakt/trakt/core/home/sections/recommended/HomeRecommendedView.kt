@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.home.sections.recommended

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration.Long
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.MOBILE_EMPTY_IMAGE_5
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.relativeDateString
import tv.trakt.trakt.common.helpers.extensions.relativeDateTimeString
import tv.trakt.trakt.common.helpers.extensions.rememberDurationFormat
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaMode
import tv.trakt.trakt.common.model.MediaMode.Media
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.common.model.recommended.RecommendedItem.MovieItem
import tv.trakt.trakt.common.model.recommended.RecommendedItem.ShowItem
import tv.trakt.trakt.core.home.sections.recommended.HomeRecommendedEvent.HideError
import tv.trakt.trakt.core.home.sections.recommended.model.FollowedComingSoon
import tv.trakt.trakt.core.home.sections.recommended.model.RecommendedMode
import tv.trakt.trakt.core.home.sections.recommended.ui.RecommendedModeChips
import tv.trakt.trakt.core.home.sections.recommended.whythis.WhyThisSheet
import tv.trakt.trakt.core.home.views.HomeEmptyView
import tv.trakt.trakt.core.movies.ui.context.sheet.MovieContextSheet
import tv.trakt.trakt.core.people.follow.ui.FollowPeopleCard
import tv.trakt.trakt.core.people.follow.ui.LocalOpenCastCrew
import tv.trakt.trakt.core.people.follow.ui.namesLabel
import tv.trakt.trakt.core.shows.ui.context.sheet.ShowContextSheet
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

private val CardFooterSpace = 10.dp
private val CardInfoHeight = 14.dp
private val CardInfoMinHeight = 16.dp
private val CardNamesSpace = 2.dp
private val SkeletonFooterHeight = 22.dp
private val MinSectionSpace = 8.dp

@Composable
internal fun HomeRecommendedView(
    modifier: Modifier = Modifier,
    viewModel: HomeRecommendedViewModel,
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    collection: UserCollectionState,
    onShowClick: (TraktId) -> Unit = {},
    onMovieClick: (TraktId) -> Unit = {},
    onListClick: (CustomList) -> Unit,
    onPersonClick: (Person) -> Unit = {},
    onMoreClick: () -> Unit = {},
    onEmptyClick: () -> Unit = {},
    onVipClick: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val resources = LocalResources.current
    val snackbar = LocalSnackbarState.current
    val openCastCrew = LocalOpenCastCrew.current

    var contextShowSheet by remember { mutableStateOf<ShowItem?>(null) }
    var contextMovieSheet by remember { mutableStateOf<MovieItem?>(null) }
    var whyThisItem by remember { mutableStateOf<RecommendedItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                HideError -> {
                    snackbar.showSnackbar(
                        message = resources.getString(R.string.error_text_unexpected_error_short),
                        duration = Long,
                    )
                }
            }
        }
    }

    HomeRecommendedContent(
        state = state,
        collectionState = collection,
        modifier = modifier,
        headerPadding = headerPadding,
        contentPadding = contentPadding,
        onCollapse = viewModel::setCollapsed,
        onRecommendedModeClick = viewModel::setRecommendedMode,
        onEmptyClick = onEmptyClick,
        onMoreClick = {
            if (!state.loading.isLoading) {
                onMoreClick()
            }
        },
        onClick = {
            when (it) {
                is ShowItem -> onShowClick(it.id)
                is MovieItem -> onMovieClick(it.id)
            }
        },
        onLongClick = {
            if (state.loading.isLoading) {
                return@HomeRecommendedContent
            }
            when (it) {
                is ShowItem -> contextShowSheet = it
                is MovieItem -> contextMovieSheet = it
            }
        },
        onPersonClick = onPersonClick,
        onFollowCardClick = {
            viewModel.logFollowCardClick()
            openCastCrew()
        },
    )

    ShowContextSheet(
        onListClick = onListClick,
        shareSource = "recommended-menu",
        show = contextShowSheet?.show,
        showRecommended = contextShowSheet?.key !in state.followed.people,
        onHideRecommendation = { viewModel.hideRecommendation(it) },
        onWhyThis = { whyThisItem = contextShowSheet },
        onDismiss = { contextShowSheet = null },
    )

    MovieContextSheet(
        onListClick = onListClick,
        shareSource = "recommended-menu",
        movie = contextMovieSheet?.movie,
        showRecommended = contextMovieSheet?.key !in state.followed.people,
        onHideRecommendation = { viewModel.hideRecommendation(it) },
        onWhyThis = { whyThisItem = contextMovieSheet },
        onDismiss = { contextMovieSheet = null },
    )

    WhyThisSheet(
        item = whyThisItem,
        onVipClick = onVipClick,
        onFollowError = {
            contextShowSheet = null
            contextMovieSheet = null
        },
        onDismiss = { whyThisItem = null },
    )
}

@Composable
internal fun HomeRecommendedContent(
    state: HomeRecommendedState,
    collectionState: UserCollectionState,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onClick: (RecommendedItem) -> Unit = {},
    onLongClick: (RecommendedItem) -> Unit = {},
    onMoreClick: () -> Unit = {},
    onEmptyClick: () -> Unit = {},
    onCollapse: (collapsed: Boolean) -> Unit = {},
    onRecommendedModeClick: (RecommendedMode) -> Unit = {},
    onPersonClick: (Person) -> Unit = {},
    onFollowCardClick: () -> Unit = {},
) {
    var animateCollapse by rememberSaveable { mutableStateOf(false) }

    val footerHeight = CardFooterSpace + CardInfoHeight + CardNamesSpace + rememberNamesHeight()
    val namesExtraHeight = footerHeight - CardFooterSpace - CardInfoMinHeight
    val sectionOverlap = namesExtraHeight
        .coerceAtMost(TraktTheme.spacing.mainSectionVerticalSpace - MinSectionSpace)

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier
            .overlapNextSection(sectionOverlap)
            .animateContentSize(
                animationSpec = if (animateCollapse) spring() else snap(),
            )
            .padding(bottom = if (state.collapsed == true) sectionOverlap else 0.dp),
    ) {
        TraktSectionHeader(
            title = stringResource(R.string.list_title_recommended),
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
            state.recommendedMode?.let { mode ->
                RecommendedModeChips(
                    selectedMode = mode,
                    headerPadding = headerPadding,
                    onModeClick = onRecommendedModeClick,
                )
            }

            val density = LocalDensity.current
            var loadingHeight by remember { mutableStateOf(0.dp) }

            Crossfade(
                targetState = state.loading,
                animationSpec = tween(200),
            ) { loading ->
                when (loading) {
                    Idle, Loading -> {
                        ContentLoadingList(
                            visible = loading.isLoading,
                            contentPadding = contentPadding,
                            modifier = Modifier
                                .onSizeChanged { loadingHeight = with(density) { it.height.toDp() } }
                                .padding(bottom = footerHeight - SkeletonFooterHeight),
                        )
                    }

                    Done -> {
                        when {
                            state.error != null -> {
                                Text(
                                    text = "${
                                        stringResource(
                                            R.string.error_text_unexpected_error_short,
                                        )
                                    }\n\n${state.error}",
                                    color = TraktTheme.colors.textSecondary,
                                    style = TraktTheme.typography.meta,
                                    maxLines = 10,
                                    modifier = Modifier
                                        .padding(contentPadding)
                                        .padding(bottom = namesExtraHeight),
                                )
                            }

                            state.isEmpty -> {
                                val inspection = LocalInspectionMode.current
                                val imageUrl = remember(inspection) {
                                    when {
                                        inspection -> null
                                        else -> Firebase.remoteConfig.getString(MOBILE_EMPTY_IMAGE_5)
                                    }
                                }

                                HomeEmptyView(
                                    text = stringResource(R.string.text_cta_recommended),
                                    buttonText = stringResource(R.string.link_text_discover_media),
                                    backgroundImageUrl = imageUrl,
                                    backgroundImage = when (imageUrl) {
                                        null -> R.drawable.ic_splash_background_2
                                        else -> null
                                    },
                                    onClick = onEmptyClick,
                                    modifier = Modifier
                                        .heightIn(min = loadingHeight)
                                        .padding(contentPadding)
                                        .padding(bottom = 6.dp + namesExtraHeight),
                                )
                            }

                            else -> {
                                ContentList(
                                    mode = state.filter?.mode,
                                    collection = collectionState,
                                    listItems = (state.items ?: emptyList()).toImmutableList(),
                                    footerHeight = footerHeight,
                                    contentPadding = contentPadding,
                                    onClick = onClick,
                                    onLongClick = onLongClick,
                                    followed = state.followed,
                                    followCardPeople = state.followCardPeople,
                                    onPersonClick = onPersonClick,
                                    onFollowCardClick = onFollowCardClick,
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
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (visible) 1F else 0F),
    ) {
        items(count = 12) {
            VerticalMediaSkeletonCard(
                chipRatio = 0.5F,
                chipSpacing = 8.dp,
            )
        }
    }
}

@Composable
private fun ContentList(
    mode: MediaMode?,
    collection: UserCollectionState,
    listState: LazyListState = rememberLazyListState(),
    listItems: ImmutableList<RecommendedItem>,
    footerHeight: Dp,
    contentPadding: PaddingValues,
    onClick: (RecommendedItem) -> Unit,
    onLongClick: (RecommendedItem) -> Unit,
    followed: FollowedComingSoon,
    followCardPeople: ImmutableList<Person>?,
    onPersonClick: (Person) -> Unit,
    onFollowCardClick: () -> Unit,
) {
    val currentList = remember { mutableIntStateOf(listContentHash(listItems, followed)) }

    LaunchedEffect(listItems, followed.hasFollowCard) {
        val hashCode = listContentHash(listItems, followed)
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
        if (followed.hasFollowCard) {
            item(key = "follow_people") {
                FollowPeopleCard(
                    people = followCardPeople,
                    onClick = onFollowCardClick,
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        )
                        .padding(bottom = footerHeight),
                )
            }
        }

        items(
            items = listItems,
            key = { it.key },
        ) { item ->
            val people = followed.people[item.key].orEmpty()
            ContentListItem(
                item = item,
                mode = mode,
                peopleNames = people.namesLabel(),
                watched = collection.isWatched(item.id, item.type, item.airedEpisodes),
                watching = collection.isWatching(item.id, item.type, item.airedEpisodes),
                watchlist = collection.isWatchlist(item.id, item.type),
                modifier = Modifier.animateItem(
                    fadeInSpec = null,
                    fadeOutSpec = null,
                ),
                onClick = { onClick(item) },
                onLongClick = { onLongClick(item) },
                onPeopleClick = { people.firstOrNull()?.let(onPersonClick) },
            )
        }
    }
}

private fun listContentHash(
    items: ImmutableList<RecommendedItem>,
    followed: FollowedComingSoon,
): Int {
    return 31 * items.hashCode() + followed.hasFollowCard.hashCode()
}

@Composable
private fun ContentListItem(
    item: RecommendedItem,
    mode: MediaMode?,
    watched: Boolean,
    watching: Boolean,
    watchlist: Boolean,
    modifier: Modifier = Modifier,
    peopleNames: String = "",
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onPeopleClick: () -> Unit = {},
) {
    VerticalMediaCard(
        modifier = modifier,
        title = item.title,
        imageUrl = item.images?.getPosterUrl(),
        watched = watched,
        watching = watching,
        watchlist = watchlist,
        onClick = onClick,
        onLongClick = onLongClick,
        chipSpacing = CardFooterSpace,
        chipContent = { chipModifier ->
            val footerText = when (item) {
                is MovieItem -> {
                    val runtime = rememberDurationFormat(item.movie.runtime?.inWholeMinutes)
                    val releaseDate = item.movie.released?.relativeDateString()
                    remember(releaseDate) {
                        if (!item.movie.isReleased) {
                            releaseDate ?: "TBA"
                        } else if (runtime != "N/A") {
                            "${item.movie.released?.year ?: item.movie.year}  •  $runtime"
                        } else {
                            "${item.movie.released?.year ?: item.movie.year}"
                        }
                    }
                }

                is ShowItem -> {
                    val airedEpisodes = stringResource(
                        R.string.tag_text_number_of_episodes,
                        item.show.airedEpisodes,
                    )
                    val releaseDate = item.show.releasedAt?.toLocal()?.relativeDateTimeString()
                    remember(releaseDate) {
                        if (!item.show.isReleased) {
                            releaseDate ?: "TBA"
                        } else {
                            buildString {
                                item.show.releasedAt?.let {
                                    append(it.toLocal().year.toString())
                                } ?: append("TBA")

                                if (item.show.airedEpisodes > 0) {
                                    append("  •  ")
                                    append(airedEpisodes)
                                }
                            }
                        }
                    }
                }
            }

            Column(
                verticalArrangement = spacedBy(CardNamesSpace),
                modifier = chipModifier,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = spacedBy(4.dp),
                    modifier = Modifier.height(CardInfoHeight),
                ) {
                    if (mode == Media) {
                        Icon(
                            painter = painterResource(item.icon),
                            contentDescription = null,
                            tint = TraktTheme.colors.chipContent,
                            modifier = Modifier
                                .size(13.dp)
                                .graphicsLayer {
                                    translationY = (-0.25).dp.toPx()
                                },
                        )
                    }

                    Text(
                        text = footerText,
                        style = TraktTheme.typography.cardTitle,
                        color = TraktTheme.colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = peopleNames,
                    style = TraktTheme.typography.cardSubtitle,
                    color = TraktTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.onClick(
                        enabled = peopleNames.isNotEmpty(),
                        onClick = onPeopleClick,
                    ),
                )
            }
        },
    )
}

@Composable
private fun rememberNamesHeight(): Dp {
    val textMeasurer = rememberTextMeasurer()
    val style = TraktTheme.typography.cardSubtitle
    val density = LocalDensity.current

    return remember(textMeasurer, style, density) {
        val height = textMeasurer.measure(text = "", style = style, maxLines = 1).size.height
        with(density) { height.toDp() }
    }
}

private fun Modifier.overlapNextSection(height: Dp): Modifier {
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, (placeable.height - height.roundToPx()).coerceAtLeast(0)) {
            placeable.place(0, 0)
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
        HomeRecommendedContent(
            state = HomeRecommendedState(
                loading = Done,
                items = EmptyImmutableList,
                recommendedMode = RecommendedMode.ComingSoon,
            ),
            collectionState = UserCollectionState.Default,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewFollowedPeople() {
    val movies = listOf(PreviewData.movie1, PreviewData.movie2).map { MovieItem(it) }

    TraktThemePreview {
        HomeRecommendedContent(
            state = HomeRecommendedState(
                loading = Done,
                items = movies.toImmutableList(),
                recommendedMode = RecommendedMode.ComingSoon,
                followed = FollowedComingSoon(
                    people = persistentMapOf(movies.first().key to persistentListOf(PreviewData.person1)),
                    hasFollowCard = true,
                ),
                followCardPeople = persistentListOf(PreviewData.person1, PreviewData.person2),
            ),
            collectionState = UserCollectionState.Default,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewFollowCardOutNow() {
    TraktThemePreview {
        HomeRecommendedContent(
            state = HomeRecommendedState(
                loading = Done,
                items = persistentListOf(MovieItem(PreviewData.movie1), MovieItem(PreviewData.movie2)),
                recommendedMode = RecommendedMode.OutNow,
                followed = FollowedComingSoon(hasFollowCard = true),
                followCardPeople = persistentListOf(PreviewData.person1, PreviewData.person2),
            ),
            collectionState = UserCollectionState.Default,
        )
    }
}
