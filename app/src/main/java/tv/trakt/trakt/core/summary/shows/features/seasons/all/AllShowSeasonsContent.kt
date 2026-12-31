@file:OptIn(ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.shows.features.seasons.all

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.reactions.Reaction
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.common.ui.theme.colors.LightColors
import tv.trakt.trakt.core.comments.model.CommentsFilter
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.shows.features.seasons.all.ui.SeasonEpisodesSection
import tv.trakt.trakt.core.summary.shows.features.seasons.all.ui.SeasonInfoSection
import tv.trakt.trakt.core.summary.shows.features.seasons.all.ui.SeasonsTitleBar
import tv.trakt.trakt.core.summary.shows.features.seasons.model.EpisodeItem
import tv.trakt.trakt.core.summary.shows.features.seasons.model.SeasonItem
import tv.trakt.trakt.core.summary.shows.features.seasons.model.SeasonsMode
import tv.trakt.trakt.core.summary.shows.features.seasons.model.ShowSeasons
import tv.trakt.trakt.core.summary.shows.features.seasons.ui.ShowSeasonsList
import tv.trakt.trakt.core.summary.ui.DetailsTabButtons
import tv.trakt.trakt.core.summary.ui.people.PeopleMode
import tv.trakt.trakt.core.summary.ui.reviews.ReviewsSection
import tv.trakt.trakt.core.summary.ui.reviews.ReviewsState
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

private const val SEASON_ITEM_WIDTH_DP = 92
private const val SEASON_ITEM_SPACING_DP = 8

private val SeasonsModeTabs = SeasonsMode.entries.toImmutableList()

@Composable
internal fun AllShowSeasonsContent(
    state: AllShowSeasonsState,
    modifier: Modifier = Modifier,
    onModeClick: ((SeasonsMode) -> Unit)? = null,
    onPeopleModeClick: ((PeopleMode) -> Unit)? = null,
    onEpisodeCountReveal: (() -> Unit)? = null,
    onCommentsFilterClick: ((CommentsFilter) -> Unit)? = null,
    onCommentsLanguageClick: ((String?) -> Unit)? = null,
    onCommentRepliesClick: ((Comment) -> Unit)? = null,
    onCommentReactionsRequest: ((Comment) -> Unit)? = null,
    onCommentReactionClick: ((Reaction, Comment) -> Unit)? = null,
    onNewCommentClick: (() -> Unit)? = null,
    onFirstReviewClick: (() -> Unit)? = null,
    onCommentReplyClick: ((Comment) -> Unit)? = null,
    onCommentReplyUserClick: ((Comment, User) -> Unit)? = null,
    onCommentEditClick: ((Comment) -> Unit)? = null,
    onCommentDeleteClick: ((Comment) -> Unit)? = null,
    onCommentReplyDeleteClick: ((Comment) -> Unit)? = null,
    onCommentTranslateClick: ((Comment) -> Unit)? = null,
    onCommentRevealSpoiler: (() -> Unit)? = null,
    onCommentUserClick: ((User) -> Unit)? = null,
    onPersonClick: ((Person, PersonCreditsRole?) -> Unit)? = null,
    onSeasonRatingClick: ((Int) -> Unit)? = null,
    onSeasonRatingRemoveClick: (() -> Unit)? = null,
    onEpisodeClick: ((EpisodeItem) -> Unit)? = null,
    onEpisodeRateClick: ((EpisodeItem, Int?) -> Unit)? = null,
    onSeasonClick: ((SeasonItem) -> Unit)? = null,
    onCheckEpisodeClick: ((EpisodeItem) -> Unit)? = null,
    onCheckEpisodeLongClick: ((EpisodeItem) -> Unit)? = null,
    onMoreClick: ((EpisodeItem) -> Unit)? = null,
    onSeasonMoreClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
) {
    val peopleSearchState = rememberTextFieldState()
    val listState = rememberLazyListState()

    val contentPadding = PaddingValues(
        horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        ScrollableBackdropImage(
            imageUrl = state.backgroundUrl,
            scrollState = listState,
            imageAlpha = 0.1F,
        )

        LazyColumn(
            state = listState,
            cacheWindow = rememberCacheWindow(0.5F),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                bottom = WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding()
                    .plus(TraktTheme.size.navigationBarHeight)
                    .plus(TraktTheme.spacing.mainPageBottomSpace),
            ),
        ) {
            item {
                SeasonsTitleBar(
                    state = state,
                    title = state.items.selectedSeason?.number?.let {
                        when (it) {
                            0 -> stringResource(R.string.text_season_specials)
                            else -> stringResource(R.string.text_season_number, it)
                        }
                    },
                    subtitle = state.show?.title,
                    onSeasonClick = {
                        onSeasonClick?.invoke(it)
                    },
                    onBackClick = {
                        onBackClick?.invoke()
                    },
                    onMoreClick = onSeasonMoreClick.takeIf {
                        state.user != null && state.items.selectedSeason != null
                    },
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = 8.dp),
                )
            }

            item {
                Crossfade(
                    targetState = state.loading,
                    animationSpec = tween(300),
                    modifier = Modifier
                        .fillMaxWidth(),
                ) { loading ->
                    when (loading) {
                        Idle, Loading -> {
                            SeasonsSkeleton(
                                contentPadding = contentPadding,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Done -> {
                            ShowSeasonsList(
                                show = state.show,
                                seasons = state.items.seasons,
                                selectedSeason = state.items.selectedSeason?.number,
                                contentPadding = contentPadding,
                                overscrollEffect = null,
                                itemWidth = SEASON_ITEM_WIDTH_DP.dp,
                                itemSpacing = SEASON_ITEM_SPACING_DP.dp,
                                snapScrollEnabled = true,
                                onSeasonClick = onSeasonClick ?: {},
                                onSeasonLongClick = {
                                    if (!state.loadingSeason.isLoading) {
                                        onSeasonMoreClick?.invoke()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item(
                key = "seasons_mode_buttons",
            ) {
                val padding = 22
                DetailsTabButtons(
                    tabs = SeasonsModeTabs,
                    mode = state.mode,
                    enabled = !state.loading.isLoading && !state.loading.isIdle,
                    onModeSelect = { onModeClick?.invoke(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)
                        .padding(top = padding.dp, bottom = (padding - 0.5).dp),
                )
            }

            when (state.mode) {
                SeasonsMode.Episodes -> {
                    SeasonEpisodesSection(
                        show = state.show,
                        season = state.items.selectedSeason?.number ?: 0,
                        episodes = state.items.selectedSeasonEpisodes,
                        loading = state.loading.isLoading || state.items.isSeasonLoading,
                        spoilersHidden = state.user?.settings?.hideSpoilers == true,
                        contentPadding = contentPadding,
                        onEpisodeClick = onEpisodeClick,
                        ratings = state.episodeRatings,
                        onRateClick = onEpisodeRateClick.takeIf { state.user != null },
                        onCheckEpisodeClick = onCheckEpisodeClick,
                        onCheckEpisodeLongClick = onCheckEpisodeLongClick,
                        onMoreClick = onMoreClick,
                    )
                }
                SeasonsMode.Info -> {
                    SeasonInfoSection(
                        state = state,
                        contentPadding = contentPadding,
                        searchState = peopleSearchState,
                        onPersonClick = { person, role -> onPersonClick?.invoke(person, role) },
                        onModeClick = { onPeopleModeClick?.invoke(it) },
                        onRatingClick = { onSeasonRatingClick?.invoke(it) },
                        onRatingRemoveClick = { onSeasonRatingRemoveClick?.invoke() },
                        onSpoilerReveal = { onEpisodeCountReveal?.invoke() },
                    )
                }
                SeasonsMode.Reviews -> {
                    ReviewsSection(
                        state = ReviewsState(
                            user = state.user,
                            comments = state.items.selectedSeasonComments,
                            replies = state.items.selectedSeasonReplies,
                            repliesLoading = state.items.selectedSeasonRepliesLoading,
                            loading = state.items.isSeasonCommentsLoading,
                            filter = state.commentsMode,
                            language = state.commentsLanguage,
                            reactions = state.commentReactions,
                            userReactions = state.userReactions,
                            translations = state.translations,
                            progressTotal = state.items.selectedSeason?.episodeCount,
                            mediaWatched = state.items.isSelectedSeasonWatched,
                            coverUrl = state.show?.images?.getFanartUrl(),
                        ),
                        contentPadding = contentPadding,
                        onFilterClick = { onCommentsFilterClick?.invoke(it) },
                        onLanguageClick = { onCommentsLanguageClick?.invoke(it) },
                        onRepliesClick = { onCommentRepliesClick?.invoke(it) },
                        onRequestReactions = { onCommentReactionsRequest?.invoke(it) },
                        onReactionClick = { reaction, comment ->
                            onCommentReactionClick?.invoke(reaction, comment)
                        },
                        onNewCommentClick = onNewCommentClick,
                        onFirstReviewClick = onFirstReviewClick,
                        onReplyClick = { onCommentReplyClick?.invoke(it) },
                        onReplyUserClick = { comment, user ->
                            onCommentReplyUserClick?.invoke(comment, user)
                        },
                        onEditCommentClick = { onCommentEditClick?.invoke(it) },
                        onDeleteCommentClick = { onCommentDeleteClick?.invoke(it) },
                        onDeleteReplyClick = { onCommentReplyDeleteClick?.invoke(it) },
                        onTranslateClick = { onCommentTranslateClick?.invoke(it) },
                        onRevealSpoiler = onCommentRevealSpoiler,
                        onUserClick = onCommentUserClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonsSkeleton(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        horizontalArrangement = spacedBy(SEASON_ITEM_SPACING_DP.dp),
        contentPadding = contentPadding,
        userScrollEnabled = false,
        overscrollEffect = null,
        modifier = modifier,
    ) {
        items(count = 5) {
            VerticalMediaSkeletonCard(
                width = SEASON_ITEM_WIDTH_DP.dp,
                secondaryChip = true,
            )
        }
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun PreviewLoaded() {
    TraktTheme {
        val seasons = (1..5).map { n ->
            SeasonItem(
                season = PreviewData.season1.copy(
                    ids = PreviewData.season1.ids.copy(trakt = n.toTraktId()),
                    number = n,
                ),
                isWatched = n < 3,
            )
        }.toImmutableList()

        val episodes = (1..6).map { n ->
            EpisodeItem(
                episode = PreviewData.episode1.copy(
                    ids = PreviewData.episode1.ids.copy(trakt = n.toTraktId()),
                    number = n,
                    title = "Episode $n",
                ),
                isWatched = n < 4,
                isCheckable = true,
            )
        }.toImmutableList()

        AllShowSeasonsContent(
            state = AllShowSeasonsState(
                show = PreviewData.show1,
                user = PreviewData.user1,
                loading = Done,
                items = ShowSeasons(
                    seasons = seasons,
                    selectedSeason = PreviewData.season1.copy(number = 1),
                    selectedSeasonEpisodes = episodes,
                ),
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
private fun PreviewLoadedLight() {
    TraktTheme(
        colors = LightColors,
    ) {
        val seasons = (1..5).map { n ->
            SeasonItem(
                season = PreviewData.season1.copy(
                    ids = PreviewData.season1.ids.copy(trakt = n.toTraktId()),
                    number = n,
                ),
                isWatched = n < 3,
            )
        }.toImmutableList()

        val episodes = (1..6).map { n ->
            EpisodeItem(
                episode = PreviewData.episode1.copy(
                    ids = PreviewData.episode1.ids.copy(trakt = n.toTraktId()),
                    number = n,
                    title = "Episode $n",
                ),
                isWatched = n < 4,
                isCheckable = true,
            )
        }.toImmutableList()

        AllShowSeasonsContent(
            state = AllShowSeasonsState(
                show = PreviewData.show1,
                user = PreviewData.user1,
                loading = Done,
                items = ShowSeasons(
                    seasons = seasons,
                    selectedSeason = PreviewData.season1.copy(number = 1),
                    selectedSeasonEpisodes = episodes,
                ),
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
private fun PreviewLoading() {
    TraktTheme {
        AllShowSeasonsContent(
            state = AllShowSeasonsState(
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
private fun PreviewEmpty() {
    TraktTheme {
        AllShowSeasonsContent(
            state = AllShowSeasonsState(
                show = PreviewData.show1,
                loading = Done,
            ),
        )
    }
}
