@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.episodes

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Alignment.Companion.TopCenter
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType.Companion.Confirm
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.LocalRatePromptVisibility
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.ifOrElse
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Images.Size
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.comments.features.media.MediaCommentsState
import tv.trakt.trakt.core.comments.features.media.MediaCommentsViewModel
import tv.trakt.trakt.core.comments.model.CommentsMedia
import tv.trakt.trakt.core.lists.features.manage.ManageListsSheet
import tv.trakt.trakt.core.ratings.ui.ratingbar.UserRatingBar
import tv.trakt.trakt.core.settings.features.cover.CoverImageSheet
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.core.share.panel.episodeShareTarget
import tv.trakt.trakt.core.summary.episodes.features.comments.EpisodeReviewsSheets
import tv.trakt.trakt.core.summary.episodes.features.comments.rememberEpisodeReviewsSheetState
import tv.trakt.trakt.core.summary.episodes.features.comments.toReviewsState
import tv.trakt.trakt.core.summary.episodes.features.context.more.EpisodeDetailsContextSheet
import tv.trakt.trakt.core.summary.episodes.features.season.EpisodeSeasonSheets
import tv.trakt.trakt.core.summary.episodes.features.season.EpisodeSeasonState
import tv.trakt.trakt.core.summary.episodes.features.season.EpisodeSeasonViewModel
import tv.trakt.trakt.core.summary.episodes.features.season.rememberEpisodeSeasonSheetState
import tv.trakt.trakt.core.summary.episodes.features.streaming.EpisodeStreamingsView
import tv.trakt.trakt.core.summary.episodes.features.streaming.EpisodeStreamingsViewModel
import tv.trakt.trakt.core.summary.episodes.features.swipehint.EpisodeSwipeHintViewModel
import tv.trakt.trakt.core.summary.episodes.model.EpisodeDetailsMode
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.shows.features.seasons.all.ui.SeasonEpisodesSection
import tv.trakt.trakt.core.summary.shows.features.seasons.ui.SeasonDropdownHeader
import tv.trakt.trakt.core.summary.social.MediaSocialActivitySheet
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity
import tv.trakt.trakt.core.summary.social.ui.MediaSocialView
import tv.trakt.trakt.core.summary.ui.DetailsActions
import tv.trakt.trakt.core.summary.ui.DetailsBackground
import tv.trakt.trakt.core.summary.ui.DetailsTabButtons
import tv.trakt.trakt.core.summary.ui.EPISODE_SHARE_SOURCE
import tv.trakt.trakt.core.summary.ui.RATE_NOW_SOURCE
import tv.trakt.trakt.core.summary.ui.RateNowShareButton
import tv.trakt.trakt.core.summary.ui.header.EpisodeDetailsHeader
import tv.trakt.trakt.core.summary.ui.header.EpisodeDetailsTitleBar
import tv.trakt.trakt.core.summary.ui.people.PeopleMode
import tv.trakt.trakt.core.summary.ui.people.PeopleSection
import tv.trakt.trakt.core.summary.ui.reviews.ReviewsSection
import tv.trakt.trakt.core.summary.ui.views.info.MetaView
import tv.trakt.trakt.helpers.extensions.spoilerFreeTitle
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.SpoilerBlur
import tv.trakt.trakt.ui.components.confirmation.RemoveConfirmationSheet
import tv.trakt.trakt.ui.components.dateselection.DateSelectionSheet
import tv.trakt.trakt.ui.extensions.isAtLeastMedium
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun EpisodeDetailsScreen(
    modifier: Modifier = Modifier,
    viewModel: EpisodeDetailsViewModel,
    swipeHintViewModel: EpisodeSwipeHintViewModel = koinViewModel(),
    onShowClick: ((Show) -> Unit),
    onPersonClick: ((Show, Episode, Person, PersonCreditsRole?) -> Unit),
    onNavigateToHistory: (Show, Episode, Int) -> Unit,
    onNavigateToAllStreamings: (Show, Episode) -> Unit,
    onNavigateToUser: (User) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val openShare = LocalOpenShare.current
    val haptic = LocalHapticFeedback.current
    val snack = LocalSnackbarState.current
    val localRateVisibility = LocalRatePromptVisibility.current

    val state by viewModel.state.collectAsStateWithLifecycle()
    val shareTarget = state.episode?.let { episode ->
        state.show?.episodeShareTarget(episode, source = EPISODE_SHARE_SOURCE)
    }
    val onShareClick = { source: String ->
        shareTarget?.let { openShare(it.copy(source = source)) }
        Unit
    }
    val swipeHint by swipeHintViewModel.state.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var contextSheet by remember { mutableStateOf(false) }
    var confirmRemoveWatchedSheet by remember { mutableStateOf(false) }
    var dateSheet by remember { mutableStateOf(false) }
    var coverImageSheet by remember { mutableStateOf(false) }
    var listsSheet by remember { mutableStateOf<ManageListsTarget?>(null) }
    var socialActivitySheet by remember { mutableStateOf<ImmutableList<MediaSocialActivity>?>(null) }

    DisposableEffect(Unit) {
        localRateVisibility.value = false

        onDispose {
            localRateVisibility.value = true
        }
    }

    val commentsMedia = state.show?.let { show ->
        state.episode?.let { episode -> CommentsMedia.ForEpisode(show, episode) }
    }
    val commentsViewModel: MediaCommentsViewModel? = commentsMedia?.let { media ->
        koinViewModel(
            key = "episode_comments",
            parameters = { parametersOf(media) },
        )
    }
    LaunchedEffect(commentsViewModel, commentsMedia) {
        commentsMedia?.let { commentsViewModel?.setMedia(it) }
    }
    val commentsState = commentsViewModel?.state?.collectAsStateWithLifecycle()?.value
    val reviewsSheetState = rememberEpisodeReviewsSheetState()

    val seasonViewModel: EpisodeSeasonViewModel? = state.show?.let { show ->
        state.episode?.let { episode ->
            koinViewModel(
                key = "episode_season_${show.ids.trakt.value}",
                parameters = { parametersOf(show, episode) },
            )
        }
    }
    val seasonState = seasonViewModel?.state?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(seasonViewModel, state.episode) {
        state.episode?.let { seasonViewModel?.setEpisode(it) }
    }
    val seasonSheetState = rememberEpisodeSeasonSheetState()
    val tabContentPadding = PaddingValues(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)
    val listState = rememberLazyListState()

    LaunchedEffect(seasonViewModel) {
        seasonViewModel?.events?.collect(viewModel::selectEpisode)
    }

    EpisodeDetailsContent(
        state = state,
        listState = listState,
        modifier = modifier,
        onShowClick = onShowClick,
        onPreviousEpisodeClick = state.adjacentEpisodes.previous?.let { { viewModel.selectEpisode(it) } },
        onNextEpisodeClick = state.adjacentEpisodes.next?.let { { viewModel.selectEpisode(it) } },
        swipeHint = swipeHint,
        onSwipeHintShown = swipeHintViewModel::dismissHint,
        onModeClick = viewModel::setMode,
        onPeopleModeClick = viewModel::setPeopleMode,
        episodesContent = seasonViewModel?.let { vm ->
            {
                val season = seasonState ?: EpisodeSeasonState()
                item(key = "season_dropdown_header") {
                    SeasonDropdownHeader(
                        seasons = season.seasons,
                        selectedSeason = state.episode?.season,
                        subtitle = season.episodes.size
                            .takeIf { it > 0 }
                            ?.let { stringResource(R.string.text_stats_episodes_count, it) },
                        onSeasonClick = vm::selectSeason,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(tabContentPadding)
                            .padding(bottom = 17.dp),
                    )
                }
                SeasonEpisodesSection(
                    show = season.show,
                    season = state.episode?.season ?: 0,
                    episodes = season.episodes,
                    loading = season.loading.isLoading || season.show == null,
                    spoilersHidden = state.user?.settings?.hideSpoilers == true,
                    contentPadding = tabContentPadding,
                    onEpisodeClick = {
                        viewModel.selectEpisode(it.episode)
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    onCheckEpisodeClick = { vm.addToWatched(it.episode) },
                    onCheckEpisodeLongClick = { seasonSheetState.date = it },
                    onMoreClick = { seasonSheetState.context = it },
                    selectedEpisodeId = state.episode?.ids?.trakt,
                    progressInPanel = true,
                )
            }
        },
        reviewsContent = commentsViewModel?.let { vm ->
            {
                ReviewsSection(
                    contentPadding = tabContentPadding,
                    state = (commentsState ?: MediaCommentsState()).toReviewsState(
                        mediaWatched = state.episodeProgress?.watched == true,
                    ),
                    onFilterClick = vm::setFilter,
                    onLanguageClick = vm::setLanguage,
                    onRepliesClick = { vm.loadReplies(it.id) },
                    onRequestReactions = { vm.loadReactions(it.id) },
                    onReactionClick = { reaction, comment -> vm.setReaction(reaction, comment.id) },
                    onNewCommentClick = { reviewsSheetState.postComment = true },
                    onReplyClick = { reviewsSheetState.postReply = it to null },
                    onReplyUserClick = { comment, user -> reviewsSheetState.postReply = comment to user },
                    onEditCommentClick = { reviewsSheetState.editComment = it },
                    onDeleteCommentClick = { reviewsSheetState.deleteComment = it },
                    onDeleteReplyClick = { reviewsSheetState.deleteReply = it },
                    onTranslateClick = vm::toggleTranslation,
                    onRevealSpoiler = vm::logSpoilerReveal,
                    onUserClick = onNavigateToUser,
                )
            }
        },
        onTrackClick = {
            if (state.episodeProgress?.watched == true) {
                confirmRemoveWatchedSheet = true
            } else {
                dateSheet = true
            }
        },
        onShareClick = onShareClick,
        onSocialActivityClick = {
            state.episodeSocials?.let {
                socialActivitySheet = it
            }
        },
        onWatchedClick = {
            val show = state.show
            val episode = state.episode
            if (show != null && episode != null) {
                onNavigateToHistory(
                    show,
                    episode,
                    state.episodeProgress?.plays ?: 0,
                )
            }
        },
        onMoreClick = {
            contextSheet = true
        },
        onPersonClick = { person, role ->
            val show = state.show
            val episode = state.episode
            if (show != null && episode != null) {
                onPersonClick(show, episode, person, role)
            }
        },
        onRatingClick = {
            viewModel.addRating(it)
            haptic.performHapticFeedback(Confirm)
        },
        onRatingRemoveClick = {
            viewModel.removeRating()
            haptic.performHapticFeedback(Confirm)
        },
        onAllStreamingsClick = {
            val show = state.show
            val episode = state.episode
            if (show != null && episode != null) {
                onNavigateToAllStreamings(show, episode)
            }
        },
        onBackClick = onNavigateBack,
    )

    if (seasonViewModel != null && seasonState != null) {
        EpisodeSeasonSheets(
            viewModel = seasonViewModel,
            state = seasonState,
            sheetState = seasonSheetState,
            user = state.user,
            onListClick = onNavigateToList,
        )
    }

    if (commentsViewModel != null && commentsState != null) {
        EpisodeReviewsSheets(
            viewModel = commentsViewModel,
            state = commentsState,
            sheetState = reviewsSheetState,
        )
    }

    EpisodeDetailsContextSheet(
        active = contextSheet,
        show = state.show,
        episode = state.episode,
        watched = state.episodeProgress?.watched == true,
        onCheckClick = {
            dateSheet = true
        },
        onListsClick = {
            val show = state.show
            val episode = state.episode
            if (show != null && episode != null) {
                listsSheet = ManageListsTarget.EpisodeTarget(show, episode)
            }
        },
        onHistoryClick = {
            val show = state.show
            val episode = state.episode
            if (show != null && episode != null) {
                onNavigateToHistory(
                    show,
                    episode,
                    state.episodeProgress?.plays ?: 0,
                )
            }
        },
        onShareClick = { onShareClick(EPISODE_SHARE_SOURCE) },
        onCoverClick = {
            coverImageSheet = true
        },
        onWhereToWatchClick = {
            val show = state.show
            val episode = state.episode
            if (show != null && episode != null) {
                onNavigateToAllStreamings(show, episode)
            }
        },
        onDismiss = {
            contextSheet = false
        },
    )

    ManageListsSheet(
        target = listsSheet,
        onListClick = onNavigateToList,
        onDismiss = {
            listsSheet = null
        },
    )

    RemoveConfirmationSheet(
        active = confirmRemoveWatchedSheet,
        onYes = {
            confirmRemoveWatchedSheet = false
            viewModel.removeFromWatched()
        },
        onNo = { confirmRemoveWatchedSheet = false },
        title = stringResource(R.string.button_text_remove_from_history),
        message = stringResource(
            R.string.warning_prompt_remove_from_watched,
            state.episode?.title ?: "",
        ),
    )

    DateSelectionSheet(
        active = dateSheet,
        title = state.show?.title ?: "",
        subtitle = state.episode?.spoilerFreeTitle() ?: "",
        nowWatchingVisible = true,
        onCheckIn = viewModel::addToCheckIn,
        onResult = viewModel::addToWatched,
        onDismiss = {
            dateSheet = false
        },
    )

    MediaSocialActivitySheet(
        activity = socialActivitySheet,
        recommendedByPath = episodePath(state.show, state.episode),
        mediaTitle = state.episode?.spoilerFreeTitle() ?: "",
        onUserClick = {
            onNavigateToUser(it)
        },
        onDismiss = {
            socialActivitySheet = null
        },
    )

    CoverImageSheet(
        mediaId = when {
            coverImageSheet -> state.episode?.ids?.trakt
            else -> null
        },
        mediaTitle = state.show?.title ?: "",
        mediaType = MediaType.Episode,
        mediaImage = state.episode?.images?.getScreenshotUrl(),
        onImageSet = {
            scope.launch {
                val info = DynamicStringResource(R.string.text_info_cover_set)
                snack.showSnackbar(info.get(context))
            }
            coverImageSheet = false
        },
        onDismiss = {
            coverImageSheet = false
        },
    )

    LaunchedEffect(state.info) {
        if (state.info == null) {
            return@LaunchedEffect
        }
        haptic.performHapticFeedback(Confirm)
        with(scope) {
            val job = launch {
                state.info?.get(context)?.let {
                    snack.showSnackbar(it)
                }
            }
            delay(ShortSnackDuration)
            job.cancel()
        }
        viewModel.clearInfo()
    }
}

@Composable
internal fun EpisodeDetailsContent(
    state: EpisodeDetailsState,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onShowClick: ((Show) -> Unit)? = null,
    onPreviousEpisodeClick: (() -> Unit)? = null,
    onNextEpisodeClick: (() -> Unit)? = null,
    swipeHint: Boolean = false,
    onSwipeHintShown: (() -> Unit)? = null,
    onModeClick: ((EpisodeDetailsMode) -> Unit)? = null,
    onPeopleModeClick: ((PeopleMode) -> Unit)? = null,
    episodesContent: (LazyListScope.() -> Unit)? = null,
    reviewsContent: (LazyListScope.() -> Unit)? = null,
    onTrackClick: (() -> Unit)? = null,
    onShareClick: ((source: String) -> Unit)? = null,
    onSocialActivityClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    onWatchedClick: (() -> Unit)? = null,
    onPersonClick: ((Person, PersonCreditsRole?) -> Unit)? = null,
    onRatingClick: ((Int) -> Unit)? = null,
    onRatingRemoveClick: (() -> Unit)? = null,
    onAllStreamingsClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
) {
    val previewMode = LocalInspectionMode.current
    val windowClass = currentWindowAdaptiveInfoV2().windowSizeClass

    val contentPadding = PaddingValues(
        top = WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding()
            .plus(16.dp),
        bottom = WindowInsets.navigationBars.asPaddingValues()
            .calculateBottomPadding()
            .plus(TraktTheme.size.navigationBarHeight)
            .plus(TraktTheme.spacing.mainPageBottomSpace),
    )

    val sectionPadding = PaddingValues(
        horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
    )

    val peopleSearchState = rememberTextFieldState()

    var ratingAlphaMaskActive by remember { mutableStateOf(false) }
    val ratingAlphaMask: Float by animateFloatAsState(
        targetValue = if (ratingAlphaMaskActive) 0.1F else 1F,
        animationSpec = tween(150),
        label = "alpha",
    )

    Box(
        contentAlignment = TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        if (state.show != null) {
            DetailsBackground(
                imageUrl = state.show.images?.getFanartUrl(Size.Thumb),
                saturation = 0F,
                imageAlpha = 0.15F,
                scrollState = listState,
                modifier = Modifier.alpha(ratingAlphaMask),
            )
        }

        if (state.show != null && state.episode != null) {
            val isReleased = state.episode.rememberReleased()

            val isWatched = remember(state.episodeProgress?.plays) {
                state.episodeProgress?.watched == true
            }

            LazyColumn(
                state = listState,
                cacheWindow = rememberCacheWindow(0.75F),
                horizontalAlignment = CenterHorizontally,
                verticalArrangement = spacedBy(0.dp),
                contentPadding = contentPadding,
                overscrollEffect = null,
            ) {
                item(key = "title_bar") {
                    EpisodeDetailsTitleBar(
                        episode = state.episode,
                        show = state.show,
                        episodeTranslation = state.episodeTranslation,
                        spoilersHidden = state.spoilersHidden,
                        onShowClick = onShowClick ?: {},
                        onShareClick = { onShareClick?.invoke(EPISODE_SHARE_SOURCE) },
                        onBackClick = onBackClick ?: {},
                        modifier = Modifier
                            .alpha(ratingAlphaMask)
                            .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)
                            .padding(bottom = 16.dp),
                    )
                }

                item(key = "header") {
                    EpisodeDetailsHeader(
                        episode = state.episode,
                        show = state.show,
                        ratings = state.episodeRatings,
                        creator = state.episodeCreator,
                        playsCount = state.episodeProgress?.plays ?: 0,
                        spoilersHidden = state.spoilersHidden,
                        loading = state.loading.isLoading || state.loadingProgress.isLoading,
                        onCreatorClick = { onPersonClick?.invoke(it, PersonCreditsRole.Directing) },
                        onWatchedClick = onWatchedClick ?: {},
                        onPreviousClick = onPreviousEpisodeClick,
                        onNextClick = onNextEpisodeClick,
                        swipeHint = swipeHint && !state.loading.isLoading,
                        onSwipeHintShown = onSwipeHintShown ?: {},
                        modifier = Modifier
                            .align(Center)
                            .alpha(ratingAlphaMask),
                    )
                }

                item {
                    DetailsActions(
                        primaryEnabled = isReleased,
                        primaryIcon = when {
                            isWatched -> R.drawable.ic_check_double
                            else -> R.drawable.ic_check_2
                        },
                        secondaryVisible = false,
                        watched = isWatched,
                        enabled = state.user != null &&
                            !state.loadingProgress.isLoading,
                        loading = state.loadingProgress.isLoading,
                        onPrimaryClick = onTrackClick,
                        onMoreClick = onMoreClick,
                        modifier = Modifier
                            .alpha(
                                when {
                                    ratingAlphaMaskActive -> ratingAlphaMask * 0.3F
                                    else -> ratingAlphaMask
                                },
                            )
                            .padding(top = 20.dp)
                            .ifOrElse(
                                windowClass.isAtLeastMedium(),
                                isTrue = Modifier.width(TraktTheme.size.detailsActionButtonsSize),
                                isFalse = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = TraktTheme.spacing.detailsHeaderHorizontalSpace,
                                    ),
                            ),
                    )
                }

                item {
                    val isLoaded = state.episodeUserRating?.loading == Done
                    DetailsRating(
                        visible = isWatched && isLoaded,
                        rating = state.episodeUserRating?.rating,
                        onRatingClick = onRatingClick ?: {},
                        onRatingRemoveClick = onRatingRemoveClick ?: {},
                        onRatingDrag = { ratingAlphaMaskActive = it },
                        onShareClick = { onShareClick?.invoke(RATE_NOW_SOURCE) },
                    )
                }

                item {
                    MediaSocialView(
                        visible = !state.episodeSocials.isNullOrEmpty(),
                        activity = state.episodeSocials,
                        recommendedByPath = episodePath(state.show, state.episode),
                        onActivityClick = {
                            onSocialActivityClick?.invoke()
                        },
                        modifier = Modifier
                            .alpha(ratingAlphaMask)
                            .fillMaxWidth()
                            .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace),
                    )
                }

                item {
                    SpoilerBlur(
                        hidden = state.spoilersHidden,
                        type = MediaType.Episode,
                    ) {
                        DetailsOverview(
                            overview = state.episode.overview,
                            overviewTranslation = state.episodeTranslation?.overview,
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .fillMaxWidth()
                                .padding(top = 18.dp)
                                .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace),
                        )
                    }
                }

                item(key = "mode_buttons") {
                    DetailsTabButtons(
                        tabs = EpisodeDetailsTabs,
                        mode = state.mode,
                        onModeSelect = { onModeClick?.invoke(it) },
                        modifier = Modifier
                            .alpha(ratingAlphaMask)
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                            .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace),
                    )
                }

                if (!previewMode) {
                    when (state.mode) {
                        EpisodeDetailsMode.Info -> {
                            item(key = "stats") {
                                MetaView(
                                    released = isReleased,
                                    plays = state.infoTab.stats?.plays ?: 0,
                                    watchers = state.infoTab.stats?.watchers ?: 0,
                                    lists = state.infoTab.stats?.lists ?: 0,
                                    favorites = null,
                                    loading = state.infoTab.statsLoading,
                                    containerColor = TraktTheme.colors.panelCardContainer,
                                    modifier = Modifier
                                        .alpha(ratingAlphaMask)
                                        .fillMaxWidth()
                                        .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)
                                        .padding(top = 4.dp, bottom = 24.dp),
                                )
                            }

                            if (isReleased && state.user != null) {
                                item(key = "streamings_${state.episode.ids.trakt.value}") {
                                    val streamingsViewModel: EpisodeStreamingsViewModel = koinViewModel(
                                        key = "episode_streamings",
                                        parameters = { parametersOf(state.show, state.episode) },
                                    )
                                    LaunchedEffect(streamingsViewModel, state.episode) {
                                        streamingsViewModel.setEpisode(state.episode)
                                    }
                                    EpisodeStreamingsView(
                                        viewModel = streamingsViewModel,
                                        headerPadding = sectionPadding,
                                        contentPadding = sectionPadding,
                                        onAllStreamingsClick = { onAllStreamingsClick?.invoke() },
                                        modifier = Modifier
                                            .alpha(ratingAlphaMask)
                                            .padding(bottom = 2.dp),
                                    )
                                }
                            }

                            PeopleSection(
                                contentPadding = sectionPadding,
                                cast = state.infoTab.cast,
                                supporting = state.infoTab.supporting,
                                crew = state.infoTab.crew,
                                mode = state.peopleMode.takeUnless {
                                    it == PeopleMode.Supporting && state.infoTab.supporting.isEmpty()
                                } ?: PeopleMode.Cast,
                                loading = state.infoTab.peopleLoading,
                                spoilerHidden = false,
                                searchState = peopleSearchState,
                                onModeClick = { onPeopleModeClick?.invoke(it) },
                                onPersonClick = { person, role -> onPersonClick?.invoke(person, role) },
                            )
                        }

                        EpisodeDetailsMode.Reviews -> {
                            reviewsContent?.invoke(this)
                        }

                        EpisodeDetailsMode.Episodes -> {
                            episodesContent?.invoke(this)
                        }
                    }
                }
            }
        }
    }
}

private val EpisodeDetailsTabs = EpisodeDetailsMode.entries.toImmutableList()

@Composable
fun DetailsRating(
    modifier: Modifier = Modifier,
    visible: Boolean,
    rating: UserRating?,
    onRatingDrag: (Boolean) -> Unit,
    onRatingClick: (Int) -> Unit,
    onRatingRemoveClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    var animated by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Center,
        modifier = modifier
            .fillMaxWidth()
            .ifOrElse(
                condition = animated,
                isTrue = Modifier,
                isFalse = Modifier.animateContentSize(
                    animationSpec = tween(200, delayMillis = 250),
                ),
            ),
    ) {
        if (visible) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(
                    horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
                ),
            ) {
                UserRatingBar(
                    rating = rating?.rating,
                    favoriteVisible = false,
                    onRatingDrag = {
                        animated = it
                        onRatingDrag(it)
                    },
                    onRatingClick = onRatingClick,
                    onRatingRemoveClick = onRatingRemoveClick,
                )
                RateNowShareButton(onClick = onShareClick)
            }
        }
    }
}

@Composable
private fun DetailsOverview(
    modifier: Modifier = Modifier,
    overview: String? = null,
    overviewTranslation: String? = null,
) {
    var isCollapsed by remember { mutableStateOf(true) }

    Crossfade(
        targetState = overviewTranslation,
        animationSpec = tween(250),
        modifier = modifier
            .fillMaxWidth()
            .onClick { isCollapsed = !isCollapsed },
    ) { translation ->
        Text(
            text = when {
                !translation.isNullOrBlank() -> translation
                overview.isNullOrBlank() -> stringResource(R.string.text_overview_placeholder)
                else -> overview
            },
            style = TraktTheme.typography.paragraphSmall,
            color = TraktTheme.colors.textSecondary,
            maxLines = if (isCollapsed) 6 else Int.MAX_VALUE,
            textAlign = TextAlign.Start,
            overflow = Ellipsis,
        )
    }
}

private fun episodePath(
    show: Show?,
    episode: Episode?,
): String? {
    if (show == null || episode == null) {
        return null
    }

    return "/shows/${show.ids.slug.value}/seasons/${episode.season}/episodes/${episode.number}"
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        EpisodeDetailsContent(
            state = EpisodeDetailsState(
                show = PreviewData.show1,
            ),
        )
    }
}
