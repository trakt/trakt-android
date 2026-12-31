@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.shows.features.actors

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.CastPerson
import tv.trakt.trakt.common.model.CrewPerson
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.summary.credits.model.CastOrCrew
import tv.trakt.trakt.core.summary.credits.model.CrewCredit
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.ui.views.CrewCreditsRow
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.SpoilerBlur
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.chips.InfoChip
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun ShowActorsView(
    viewModel: ShowActorsViewModel,
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onPersonClick: (Person, PersonCreditsRole) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ShowActorsContent(
        state = state,
        modifier = modifier,
        headerPadding = headerPadding,
        contentPadding = contentPadding,
        onCollapse = viewModel::setCollapsed,
        onEpisodeCountReveal = viewModel::logEpisodeCountReveal,
        onPersonClick = onPersonClick,
        onMoreClick = onMoreClick,
    )
}

@Composable
private fun ShowActorsContent(
    state: ShowActorsState,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onCollapse: (collapsed: Boolean) -> Unit = {},
    onEpisodeCountReveal: () -> Unit = {},
    onPersonClick: (Person, PersonCreditsRole) -> Unit = { _, _ -> },
    onMoreClick: (() -> Unit)? = null,
) {
    val people = state.people
    if (people?.isEmpty == true && state.loading == Done) {
        return
    }

    var animateCollapse by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier
            .animateContentSize(
                animationSpec = if (animateCollapse) spring() else snap(),
            ),
    ) {
        TraktSectionHeader(
            title = stringResource(
                when {
                    people?.crew.isNullOrEmpty() -> R.string.list_title_actors
                    else -> R.string.drawer_meta_info_crew
                },
            ),
            collapsed = state.collapsed ?: false,
            onCollapseClick = {
                animateCollapse = true
                val current = (state.collapsed ?: false)
                onCollapse(!current)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(headerPadding)
                .onClick(enabled = state.loading == Done) {
                    onMoreClick?.invoke()
                },
        )

        if (state.collapsed != true) {
            Crossfade(
                targetState = state.loading,
                animationSpec = tween(200),
            ) { loading ->
                when (loading) {
                    Idle, Loading -> {
                        ContentLoading(
                            visible = loading.isLoading,
                            contentPadding = contentPadding,
                        )
                    }

                    Done -> {
                        if (people?.crew.isNullOrEmpty()) {
                            ContentList(
                                listItems = people?.cast ?: EmptyImmutableList,
                                contentPadding = contentPadding,
                                spoilersHidden = state.spoilersHidden,
                                onEpisodeCountReveal = onEpisodeCountReveal,
                                onPersonClick = { onPersonClick(it, PersonCreditsRole.Acting) },
                            )
                        } else {
                            CrewCreditsRow(
                                credits = people.crew,
                                contentPadding = contentPadding,
                                spoilersHidden = state.spoilersHidden,
                                onEpisodeCountReveal = onEpisodeCountReveal,
                                onPersonClick = onPersonClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContentList(
    listItems: ImmutableList<CastPerson>,
    contentPadding: PaddingValues,
    spoilersHidden: Boolean,
    onEpisodeCountReveal: () -> Unit,
    onPersonClick: (Person) -> Unit,
) {
    val listState = rememberLazyListState()

    LazyRow(
        state = listState,
        cacheWindow = rememberCacheWindow(1F),
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
    ) {
        items(
            items = listItems,
            key = { it.person.ids.trakt.value },
        ) { item ->
            VerticalMediaCard(
                title = "",
                imageUrl = item.images?.getPortraitUrl() ?: item.person.images?.getHeadshotUrl(),
                fallbackImageUrl = item.person.images?.getHeadshotUrl(),
                onClick = { onPersonClick(item.person) },
                more = false,
                cardContent = {
                    if (item.episodesCount > 0) {
                        SpoilerBlur(
                            hidden = spoilersHidden,
                            onReveal = onEpisodeCountReveal,
                        ) {
                            InfoChip(
                                text = stringResource(R.string.tag_text_number_of_episodes, item.episodesCount),
                                containerColor = TraktTheme.colors.chipContainerOnContent,
                            )
                        }
                    }
                },
                chipContent = {
                    Column(
                        verticalArrangement = Arrangement.Absolute.spacedBy(1.dp),
                        modifier = Modifier.onClick { onPersonClick(item.person) },
                    ) {
                        Text(
                            text = item.person.name,
                            style = TraktTheme.typography.cardTitle,
                            color = TraktTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = Ellipsis,
                        )

                        Text(
                            text = item.characters.firstOrNull() ?: "N/A",
                            style = TraktTheme.typography.cardSubtitle,
                            color = TraktTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = Ellipsis,
                        )
                    }
                },
                modifier = Modifier.animateItem(
                    fadeInSpec = null,
                    fadeOutSpec = null,
                ),
            )
        }
    }
}

@Composable
private fun ContentLoading(
    visible: Boolean = true,
    contentPadding: PaddingValues,
) {
    LazyRow(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        userScrollEnabled = false,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (visible) 1F else 0F),
    ) {
        items(count = 12) {
            VerticalMediaSkeletonCard(
                secondaryChip = true,
            )
        }
    }
}

@OptIn(ExperimentalCoilApi::class)
@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.Blue.toArgb())
        }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            ShowActorsContent(
                state = ShowActorsState(),
            )
        }
    }
}

@OptIn(ExperimentalCoilApi::class)
@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview2() {
    TraktTheme {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.Blue.toArgb())
        }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            ShowActorsContent(
                state = ShowActorsState(
                    loading = Loading,
                ),
            )
        }
    }
}

@OptIn(ExperimentalCoilApi::class)
@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview3() {
    TraktTheme {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.Blue.toArgb())
        }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            ShowActorsContent(
                state = ShowActorsState(
                    people = CastOrCrew(
                        crew = persistentListOf(
                            CrewCredit(
                                crew = CrewPerson(
                                    person = PreviewData.person1,
                                    jobs = persistentListOf("Creator", "Director"),
                                    episodesCount = 6,
                                ),
                                firstRole = PersonCreditsRole.CreatedBy,
                            ),
                        ),
                    ),
                    loading = Done,
                ),
            )
        }
    }
}
