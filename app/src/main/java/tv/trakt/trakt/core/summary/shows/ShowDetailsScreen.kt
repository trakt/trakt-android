@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.shows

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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.LocalRatePromptVisibility
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.LocalWatchlistPromptState
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.customAnnotatedString
import tv.trakt.trakt.common.helpers.extensions.ifOrElse
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExtraVideo
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.NoteType
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.model.reactions.MediaReactionsTarget
import tv.trakt.trakt.common.ui.composables.LocalSpoilerState
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.comments.model.CommentsFilter
import tv.trakt.trakt.core.comments.model.CommentsMedia
import tv.trakt.trakt.core.lists.features.manage.ManageListsSheet
import tv.trakt.trakt.core.notes.NotesViewModel
import tv.trakt.trakt.core.notes.ui.NoteEditorSheet
import tv.trakt.trakt.core.notes.ui.NotesSheet
import tv.trakt.trakt.core.ratings.ui.ratingbar.UserRatingBar
import tv.trakt.trakt.core.settings.features.cover.CoverImageSheet
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.core.summary.MediaDetailsButtonsView
import tv.trakt.trakt.core.summary.awards.AwardsSheet
import tv.trakt.trakt.core.summary.awards.AwardsState
import tv.trakt.trakt.core.summary.awards.AwardsViewModel
import tv.trakt.trakt.core.summary.livingposter.LivingPosterView
import tv.trakt.trakt.core.summary.lore.MediaLoreState
import tv.trakt.trakt.core.summary.lore.MediaLoreViewModel
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.recap.SeasonRecapState
import tv.trakt.trakt.core.summary.recap.SeasonRecapViewModel
import tv.trakt.trakt.core.summary.sentiment.model.MediaInsights
import tv.trakt.trakt.core.summary.shows.features.actors.ShowActorsView
import tv.trakt.trakt.core.summary.shows.features.comments.ShowCommentsView
import tv.trakt.trakt.core.summary.shows.features.context.more.ShowDetailsContextSheet
import tv.trakt.trakt.core.summary.shows.features.extras.ShowExtrasView
import tv.trakt.trakt.core.summary.shows.features.info.ShowInfoSheet
import tv.trakt.trakt.core.summary.shows.features.lists.ShowListsView
import tv.trakt.trakt.core.summary.shows.features.progress.ShowProgressSheet
import tv.trakt.trakt.core.summary.shows.features.related.ShowRelatedView
import tv.trakt.trakt.core.summary.shows.features.seasons.ShowSeasonsView
import tv.trakt.trakt.core.summary.shows.features.seasons.ShowSeasonsViewModel
import tv.trakt.trakt.core.summary.shows.features.sentiment.ShowSentimentView
import tv.trakt.trakt.core.summary.shows.features.streaming.ShowStreamingsView
import tv.trakt.trakt.core.summary.shows.features.trivia.ShowTriviaView
import tv.trakt.trakt.core.summary.social.MediaSocialActivitySheet
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity
import tv.trakt.trakt.core.summary.soundtrack.SoundtrackView
import tv.trakt.trakt.core.summary.ui.DetailsActions
import tv.trakt.trakt.core.summary.ui.DetailsBackground
import tv.trakt.trakt.core.summary.ui.DetailsSocialRow
import tv.trakt.trakt.core.summary.ui.MEDIA_SHARE_SOURCE
import tv.trakt.trakt.core.summary.ui.RATE_NOW_SOURCE
import tv.trakt.trakt.core.summary.ui.RateNowShareButton
import tv.trakt.trakt.core.summary.ui.header.ShowDetailsHeader
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.SpoilerBlur
import tv.trakt.trakt.ui.components.confirmation.ConfirmationSheet
import tv.trakt.trakt.ui.components.confirmation.RemoveConfirmationSheet
import tv.trakt.trakt.ui.components.dateselection.DateSelectionSheet
import tv.trakt.trakt.ui.extensions.isAtLeastMedium
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration
import tv.trakt.trakt.ui.snackbar.showFavoriteNotePrompt
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun ShowDetailsScreen(
    modifier: Modifier = Modifier,
    viewModel: ShowDetailsViewModel,
    notesViewModel: NotesViewModel,
    loreViewModel: MediaLoreViewModel,
    recapViewModel: SeasonRecapViewModel,
    awardsViewModel: AwardsViewModel,
    onShowClick: ((Show) -> Unit),
    onEpisodeClick: (showId: TraktId, episode: Episode) -> Unit,
    onCommentsClick: ((Show, CommentsFilter) -> Unit),
    onListClick: ((Show, CustomList) -> Unit),
    onPersonClick: ((Show, Person, PersonCreditsRole) -> Unit),
    onTriviaClick: ((Show) -> Unit)? = null,
    onLoreClick: ((Show) -> Unit)? = null,
    onRecapClick: ((Show) -> Unit)? = null,
    onPersonLinkClick: ((Show, SlugId) -> Unit)? = null,
    onSentimentClick: ((Show, MediaInsights) -> Unit)? = null,
    onTrailerClick: (String) -> Unit,
    onExtraClick: (ExtraVideo) -> Unit,
    onAllSeasonsClick: (Show, Int?) -> Unit,
    onNavigateToHistory: (Show, watched: Int) -> Unit,
    onNavigateToAllStreamings: (Show) -> Unit,
    onNavigateToAllCredits: (Show) -> Unit,
    onNavigateToAllSoundtrack: (Show, currentSeason: Int?) -> Unit,
    onNavigateToUser: ((User) -> Unit)? = null,
    onNavigateToWatchlist: () -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateVip: (VipUpsellSource) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val openShare = LocalOpenShare.current
    val haptic = LocalHapticFeedback.current
    val snack = LocalSnackbarState.current
    val watchlistPrompt = LocalWatchlistPromptState.current
    val localRateVisibility = LocalRatePromptVisibility.current

    val state by viewModel.state.collectAsStateWithLifecycle()
    val notesState by notesViewModel.state.collectAsStateWithLifecycle()
    val loreState by loreViewModel.state.collectAsStateWithLifecycle()
    val recapState by recapViewModel.state.collectAsStateWithLifecycle()
    val awardsState by awardsViewModel.state.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var notesSheet by remember { mutableStateOf(false) }
    var detailsSheet by remember { mutableStateOf<Show?>(null) }
    var contextSheet by remember { mutableStateOf<Show?>(null) }
    var listsSheet by remember { mutableStateOf<Show?>(null) }
    var progressSheet by remember { mutableStateOf<Show?>(null) }
    var confirmAddWatchedSheet by remember { mutableStateOf(false) }
    var confirmWatchAgainSheet by remember { mutableStateOf(false) }
    var confirmRemoveWatchedSheet by remember { mutableStateOf(false) }
    var confirmRemoveWatchlistSheet by remember { mutableStateOf(false) }
    var dateSheet by remember { mutableStateOf(false to false) }
    var coverImageSheet by remember { mutableStateOf<Show?>(null) }
    var awardsSheet by remember { mutableStateOf(false) }
    var socialActivitySheet by remember { mutableStateOf<ImmutableList<MediaSocialActivity>?>(null) }

    DisposableEffect(Unit) {
        localRateVisibility.value = false

        onDispose {
            localRateVisibility.value = true
        }
    }

    ShowDetailsContent(
        state = state,
        modifier = modifier,
        onNavigateToList = onNavigateToList,
        onInfoClick = {
            state.show?.let {
                detailsSheet = it
            }
        },
        onPersonClick = { person, role ->
            state.show?.let { show ->
                onPersonClick(show, person, role)
            }
        },
        onShowClick = onShowClick,
        onEpisodeClick = {
            state.show?.let { show ->
                viewModel.navigateToEpisode(show, it)
            }
        },
        onListClick = {
            state.show?.let { show ->
                onListClick(show, it)
            }
        },
        onTrackClick = {
            progressSheet = state.show
        },
        onShareClick = { source ->
            state.show?.let { openShare(it.toShareTarget(source)) }
        },
        notes = notesState.hasNotes,
        onNotesClick = { notesSheet = true },
        onSocialActivityClick = {
            state.showSocials?.let {
                socialActivitySheet = it
            }
        },
        onTrailerClick = {
            state.show?.trailer?.let { url ->
                viewModel.logTrailer()
                onTrailerClick(url)
            }
        },
        onLightsaberToggle = viewModel::logLightsaber,
        onExtraClick = { extra ->
            viewModel.logExtra(extra)
            onExtraClick(extra)
        },
        onWatchedClick = {
            state.show?.let {
                onNavigateToHistory(it, state.showProgress?.plays ?: 0)
            }
        },
        onWatchlistClick = {
            if (state.showProgress?.inWatchlist == true) {
                confirmRemoveWatchlistSheet = true
            } else {
                viewModel.toggleWatchlist()
            }
        },
        onListsClick = {
            listsSheet = state.show
        },
        onMoreClick = {
            contextSheet = state.show
        },
        onMoreCommentsClick = { filter ->
            state.show?.let {
                onCommentsClick(it, filter)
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
        onFavoriteClick = {
            viewModel.toggleFavorite(
                state.showUserRating?.rating?.favorite != true,
            )
        },
        onTriviaClick = {
            state.show?.let { show ->
                onTriviaClick?.invoke(show)
            }
        },
        awardsState = awardsState,
        onAwardsClick = {
            awardsViewModel.onOpen()
            awardsSheet = true
        },
        recapState = recapState,
        onRecapClick = {
            state.show?.let { show ->
                recapViewModel.onOpen()
                onRecapClick?.invoke(show)
            }
        },
        loreState = loreState,
        onLoreClick = {
            state.show?.let { show ->
                loreViewModel.onOpen()
                onLoreClick?.invoke(show)
            }
        },
        onPersonLinkClick = { slug ->
            state.show?.let { show ->
                onPersonLinkClick?.invoke(show, slug)
            }
        },
        onSentimentClick = { insights ->
            state.show?.let { show ->
                onSentimentClick?.invoke(show, insights)
            }
        },
        onAllSeasonsClick = onAllSeasonsClick,
        onAllStreamingsClick = {
            state.show?.let { show ->
                onNavigateToAllStreamings(show)
            }
        },
        onAllCreditsClick = {
            state.show?.let { show ->
                onNavigateToAllCredits(show)
            }
        },
        onAllSoundtrackClick = { currentSeason ->
            state.show?.let { show ->
                onNavigateToAllSoundtrack(show, currentSeason)
            }
        },
        onNavigateToUser = onNavigateToUser,
        onVipClick = onNavigateVip,
        onBackClick = onNavigateBack,
    )

    ShowInfoSheet(
        show = detailsSheet,
        onPersonClick = { person, role ->
            state.show?.let { show ->
                onPersonClick(show, person, role)
            }
        },
        onDismiss = {
            detailsSheet = null
        },
    )

    ManageListsSheet(
        target = listsSheet?.let(ManageListsTarget::ShowTarget),
        inWatchlist = state.showProgress?.inWatchlist == true,
        onWatchlistClick = {
            viewModel.toggleWatchlist()
        },
        onWatchlistOpenClick = onNavigateToWatchlist,
        onListClick = { list ->
            state.show?.let { show ->
                onListClick(show, list)
            }
        },
        onDismiss = {
            listsSheet = null
        },
    )

    ShowProgressSheet(
        show = progressSheet,
        onMarkWatchedClick = {
            progressSheet = null
            confirmAddWatchedSheet = true
        },
        onRemoveWatchedClick = {
            confirmRemoveWatchedSheet = true
        },
        onDismiss = {
            progressSheet = null
        },
    )

    ShowDetailsContextSheet(
        show = contextSheet,
        showProgress = state.showProgress,
        notes = notesState.hasNotes,
        onNotesClick = { notesSheet = true },
        onHistoryClick = {
            contextSheet = null
            state.show?.let { onNavigateToHistory(it, state.showProgress?.plays ?: 0) }
        },
        onCheckClick = {
            confirmWatchAgainSheet = true
        },
        onListsClick = {
            listsSheet = state.show
        },
        onCoverClick = {
            coverImageSheet = state.show
        },
        onWhereToWatchClick = {
            state.show?.let(onNavigateToAllStreamings)
        },
        onDismiss = {
            contextSheet = null
        },
    )

    ConfirmationSheet(
        active = confirmAddWatchedSheet,
        holdToYes = true,
        onYes = {
            confirmAddWatchedSheet = false
            dateSheet = true to false
        },
        onNo = { confirmAddWatchedSheet = false },
        title = stringResource(R.string.button_text_mark_as_watched),
        annotatedMessage = customAnnotatedString(
            stringResource(
                R.string.warning_prompt_mark_as_watched_show_android,
                state.showProgress?.unwatchedCount ?: state.show?.airedEpisodes ?: 0,
                state.show?.title ?: "",
            ),
            style = TraktTheme.typography.paragraph.toSpanStyle()
                .copy(
                    fontWeight = FontWeight.W600,
                    textDecoration = TextDecoration.Underline,
                ),
        ),
        yesText = stringResource(R.string.button_text_hold_to_confirm),
    )

    ConfirmationSheet(
        active = confirmWatchAgainSheet,
        holdToYes = true,
        onYes = {
            confirmWatchAgainSheet = false
            dateSheet = true to true
        },
        onNo = { confirmWatchAgainSheet = false },
        title = stringResource(R.string.button_text_mark_as_watched),
        annotatedMessage = customAnnotatedString(
            stringResource(
                R.string.warning_prompt_mark_as_watched_show_android,
                state.show?.airedEpisodes ?: 0,
                state.show?.title ?: "",
            ),
            style = TraktTheme.typography.paragraph.toSpanStyle()
                .copy(
                    fontWeight = FontWeight.W600,
                    textDecoration = TextDecoration.Underline,
                ),
        ),
        yesText = stringResource(R.string.button_text_hold_to_confirm),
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
            state.show?.title ?: "",
        ),
    )

    RemoveConfirmationSheet(
        active = confirmRemoveWatchlistSheet,
        onYes = {
            confirmRemoveWatchlistSheet = false
            viewModel.toggleWatchlist()
        },
        onNo = { confirmRemoveWatchlistSheet = false },
        title = stringResource(R.string.button_text_watchlist),
        message = stringResource(
            R.string.warning_prompt_remove_from_watchlist,
            state.show?.title ?: "",
        ),
    )

    DateSelectionSheet(
        active = dateSheet.first,
        title = state.show?.title ?: "",
        onResult = { result ->
            viewModel.addToWatched(watchAgain = dateSheet.second, customDate = result)
        },
        onDismiss = {
            dateSheet = false to false
        },
    )

    CoverImageSheet(
        mediaId = coverImageSheet?.ids?.trakt,
        mediaTitle = coverImageSheet?.title ?: "",
        mediaType = MediaType.Show,
        mediaImage = state.show?.images?.getFanartUrl(),
        onImageSet = {
            scope.launch {
                val info = DynamicStringResource(R.string.text_info_cover_set)
                snack.showSnackbar(info.get(context))
            }
            coverImageSheet = null
        },
        onDismiss = {
            coverImageSheet = null
        },
    )

    AwardsSheet(
        active = awardsSheet,
        groups = awardsState.groups,
        mediaTitle = state.show?.title.orEmpty(),
        onPersonClick = { slug ->
            state.show?.let { onPersonLinkClick?.invoke(it, slug) }
        },
        onDismiss = { awardsSheet = false },
    )

    MediaSocialActivitySheet(
        activity = socialActivitySheet,
        recommendedByPath = state.show?.let { "/shows/${it.ids.slug.value}" },
        mediaTitle = state.show?.title ?: "",
        onUserClick = {
            onNavigateToUser?.invoke(it)
        },
        onDismiss = {
            socialActivitySheet = null
        },
    )

    LaunchedEffect(state.navigateEpisode) {
        state.navigateEpisode?.let {
            onEpisodeClick(it.first, it.second)
            viewModel.clearNavigation()
        }
    }

    NotesSheet(
        active = notesSheet,
        title = state.show?.title.orEmpty(),
        notes = notesState.notes,
        deleting = notesState.loadingDelete.isLoading,
        onEditClick = notesViewModel::editNote,
        onDeleteConfirm = notesViewModel::deleteNote,
        onDismiss = { notesSheet = false },
    )

    NoteEditorSheet(
        editor = notesState.editor,
        title = state.show?.title.orEmpty(),
        loading = notesState.loadingEditor.isLoading,
        error = notesState.error,
        onSubmitClick = notesViewModel::submitNote,
        onErrorClick = notesViewModel::clearError,
        onDismiss = notesViewModel::closeEditor,
    )

    LaunchedEffect(state.notePrompt) {
        if (!state.notePrompt) {
            return@LaunchedEffect
        }
        haptic.performHapticFeedback(Confirm)
        viewModel.clearNotePrompt()
        scope.launch {
            snack.showFavoriteNotePrompt(context.resources) {
                notesViewModel.addNote(NoteType.Favorites)
            }
        }
    }

    LaunchedEffect(state.watchlistPrompt) {
        val show = state.show
        if (!state.watchlistPrompt || show == null) {
            return@LaunchedEffect
        }
        haptic.performHapticFeedback(Confirm)
        viewModel.clearWatchlistPrompt()
        if (listsSheet != null) {
            return@LaunchedEffect
        }
        scope.launch {
            watchlistPrompt.show(
                show = show,
                onChangeList = { listsSheet = show },
            )
        }
    }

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
internal fun ShowDetailsContent(
    state: ShowDetailsState,
    loreState: MediaLoreState = MediaLoreState(),
    recapState: SeasonRecapState = SeasonRecapState(),
    awardsState: AwardsState = AwardsState(),
    modifier: Modifier = Modifier,
    onShowClick: ((Show) -> Unit)? = null,
    onEpisodeClick: ((Episode) -> Unit)? = null,
    onTrackClick: (() -> Unit)? = null,
    onShareClick: ((source: String) -> Unit)? = null,
    notes: Boolean = false,
    onNotesClick: (() -> Unit)? = null,
    onSocialActivityClick: (() -> Unit)? = null,
    onInfoClick: (() -> Unit)? = null,
    onWatchedClick: (() -> Unit)? = null,
    onTrailerClick: (() -> Unit)? = null,
    onLightsaberToggle: ((Boolean) -> Unit)? = null,
    onExtraClick: ((ExtraVideo) -> Unit)? = null,
    onListsClick: (() -> Unit)? = null,
    onWatchlistClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    onMoreCommentsClick: ((CommentsFilter) -> Unit)? = null,
    onPersonClick: ((Person, PersonCreditsRole) -> Unit)? = null,
    onListClick: ((CustomList) -> Unit)? = null,
    onNavigateToList: (CustomList) -> Unit = {},
    onRatingClick: ((Int) -> Unit)? = null,
    onRatingRemoveClick: (() -> Unit)? = null,
    onFavoriteClick: (() -> Unit)? = null,
    onTriviaClick: (() -> Unit)? = null,
    onLoreClick: (() -> Unit)? = null,
    onRecapClick: (() -> Unit)? = null,
    onAwardsClick: (() -> Unit)? = null,
    onPersonLinkClick: ((SlugId) -> Unit)? = null,
    onSentimentClick: ((MediaInsights) -> Unit)? = null,
    onAllSeasonsClick: ((Show, Int?) -> Unit)? = null,
    onAllStreamingsClick: (() -> Unit)? = null,
    onAllCreditsClick: (() -> Unit)? = null,
    onAllSoundtrackClick: ((currentSeason: Int?) -> Unit)? = null,
    onNavigateToUser: ((User) -> Unit)? = null,
    onVipClick: ((VipUpsellSource) -> Unit)? = null,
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

    val listState = rememberLazyListState()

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
        state.show?.let { show ->
            val isReleased = show.rememberReleased()

            val isWatched = remember(state.showProgress) {
                state.showProgress?.isWatched == true
            }

            val isWatching = remember(state.showProgress) {
                state.showProgress?.isWatching == true
            }

            DetailsBackground(
                imageUrl = show.images?.getFanartUrl(Images.Size.Thumb),
                color = show.colors?.colors?.second,
                scrollState = listState,
                modifier = Modifier.alpha(ratingAlphaMask),
            )

            LazyColumn(
                state = listState,
                cacheWindow = rememberCacheWindow(0.75F),
                horizontalAlignment = CenterHorizontally,
                verticalArrangement = spacedBy(0.dp),
                contentPadding = contentPadding,
                overscrollEffect = null,
            ) {
                item {
                    ShowDetailsHeader(
                        show = show,
                        showTranslation = state.showTranslation,
                        ratings = state.showRatings,
                        creators = state.showCreators,
                        watched = state.showProgress?.isWatched == true,
                        watching = state.showProgress?.isWatching == true,
                        loading = state.loading.isLoading ||
                            state.loadingProgress.isLoading,
                        onCreatorClick = { onPersonClick?.invoke(it, PersonCreditsRole.CreatedBy) },
                        onBackClick = onBackClick ?: {},
                        onShareClick = { onShareClick?.invoke(MEDIA_SHARE_SOURCE) },
                        notes = notes,
                        onNotesClick = onNotesClick ?: {},
                        onInfoClick = onInfoClick ?: {},
                        onWatchedClick = onWatchedClick ?: {},
                        modifier = Modifier
                            .align(Center)
                            .alpha(ratingAlphaMask),
                        posterOverlay = { onReady ->
                            LivingPosterView(
                                viewModel = koinViewModel(
                                    parameters = { parametersOf(MediaType.Show, show.ids.trakt) },
                                ),
                                onReady = onReady,
                            )
                        },
                    )
                }

                item {
                    DetailsActions(
                        primaryEnabled = isReleased,
                        primaryIcon = when {
                            isWatched -> R.drawable.ic_check_double
                            isWatching -> R.drawable.ic_check_2
                            else -> R.drawable.ic_check_2
                        },
                        enabled = state.user != null &&
                            !state.loadingProgress.isLoading &&
                            !state.loadingLists.isLoading,
                        loading = state.loadingProgress.isLoading ||
                            state.loadingLists.isLoading,
                        watched = isWatched,
                        progress = state.showProgress?.progressStep ?: 0,
                        watchlist = state.showProgress?.inWatchlist,
                        trailer = !show.trailer.isNullOrBlank(),
                        lightsaber = state.lightsaber,
                        onPrimaryClick = onTrackClick,
                        onSecondaryClick = onWatchlistClick,
                        onSecondaryLongClick = onListsClick,
                        onTrailerClick = onTrailerClick,
                        onLightsaberToggle = onLightsaberToggle,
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
                                        horizontal = TraktTheme.spacing.detailsActionsHorizontalSpace,
                                    ),
                            ),
                    )
                }

                item {
                    val isLoaded = state.showUserRating?.loading == LoadingState.Done
                    DetailsRating(
                        visible = (isWatched || isWatching) && isLoaded,
                        rating = state.showUserRating?.rating,
                        loading = state.loadingFavorite.isLoading,
                        onRatingDrag = {
                            ratingAlphaMaskActive = it
                        },
                        onRatingClick = onRatingClick ?: {},
                        onRatingRemoveClick = onRatingRemoveClick ?: {},
                        onFavoriteClick = onFavoriteClick ?: {},
                        onShareClick = { onShareClick?.invoke(RATE_NOW_SOURCE) },
                    )
                }

                item {
                    DetailsSocialRow(
                        target = MediaReactionsTarget(
                            type = MediaType.Show,
                            id = show.ids.trakt,
                        ),
                        recommendedByPath = "/shows/${show.ids.slug.value}",
                        socials = state.showSocials,
                        onActivityClick = {
                            onSocialActivityClick?.invoke()
                        },
                        modifier = Modifier
                            .alpha(ratingAlphaMask)
                            .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace),
                    )
                }

                item {
                    SpoilerBlur(
                        hidden = LocalSpoilerState.current.enabled && state.showProgress?.isEveryEpisodeWatched != true,
                        type = MediaType.Show,
                    ) {
                        DetailsOverview(
                            overview = show.overview,
                            overviewTranslation = state.showTranslation?.overview,
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .fillMaxWidth()
                                .padding(top = 18.dp)
                                .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace),
                        )
                    }
                }

                item {
                    MediaDetailsButtonsView(
                        awardsState = awardsState,
                        loreState = loreState,
                        recapState = recapState,
                        onAwardsClick = { onAwardsClick?.invoke() },
                        onLoreClick = { onLoreClick?.invoke() },
                        onRecapClick = { onRecapClick?.invoke() },
                        modifier = Modifier
                            .alpha(ratingAlphaMask)
                            .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace),
                    )
                }

                if (!previewMode) {
                    val showStreamings = (state.user != null) && isReleased
                    val buttonsVisible = awardsState.visible || loreState.visible || recapState.visible
                    val sectionGap = if (buttonsVisible) 17.dp else 24.dp

                    if (showStreamings) {
                        item {
                            ShowStreamingsView(
                                viewModel = koinViewModel(
                                    parameters = { parametersOf(show) },
                                ),
                                headerPadding = sectionPadding,
                                contentPadding = sectionPadding,
                                onAllStreamingsClick = { onAllStreamingsClick?.invoke() },
                                modifier = Modifier
                                    .alpha(ratingAlphaMask)
                                    .padding(top = sectionGap),
                            )
                        }
                    }

                    if (isReleased) {
                        item {
                            ShowSentimentView(
                                viewModel = koinViewModel(
                                    parameters = {
                                        parametersOf(
                                            show.ids.trakt,
                                            MediaType.Show,
                                            MediaGenre.Documentary in show.genres,
                                        )
                                    },
                                ),
                                headerPadding = sectionPadding,
                                contentPadding = sectionPadding,
                                onSentimentClick = { insights ->
                                    onSentimentClick?.invoke(insights)
                                },
                                modifier = Modifier
                                    .alpha(ratingAlphaMask)
                                    .padding(
                                        top = when {
                                            showStreamings -> 32.dp
                                            else -> sectionGap
                                        } - TraktTheme.spacing.shadowClipSpace,
                                    ),
                            )
                        }
                    }

                    item {
                        ShowSeasonsView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(show) },
                            ),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            user = state.user,
                            onEpisodeClick = onEpisodeClick ?: {},
                            onAllSeasonsClick = { onAllSeasonsClick?.invoke(show, it) },
                            onListClick = onNavigateToList,
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp - TraktTheme.spacing.shadowClipSpace),
                        )
                    }

                    item {
                        ShowActorsView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(show) },
                            ),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onPersonClick = { onPersonClick?.invoke(it, PersonCreditsRole.Acting) },
                            onMoreClick = { onAllCreditsClick?.invoke() },
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp),
                        )
                    }

                    item {
                        ShowCommentsView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(CommentsMedia.ForShow(show)) },
                            ),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            gifPaused = listState.isScrollInProgress,
                            mediaWatched = state.showProgress?.isEveryEpisodeWatched == true,
                            onMoreClick = onMoreCommentsClick,
                            onUserClick = onNavigateToUser,
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp),
                        )
                    }

                    item {
                        ShowExtrasView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(show) },
                            ),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onVideoClick = onExtraClick ?: {},
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp - TraktTheme.spacing.shadowClipSpace),
                        )
                    }

                    item {
                        val seasonsViewModel: ShowSeasonsViewModel = koinViewModel(
                            parameters = { parametersOf(show) },
                        )
                        val seasonsState by seasonsViewModel.state.collectAsStateWithLifecycle()

                        SoundtrackView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(MediaType.Show, show.ids.trakt) },
                            ),
                            title = show.title,
                            posterUrl = show.images?.getPosterUrl(),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onVipClick = { onVipClick?.invoke(VipUpsellSource.Soundtrack) },
                            onMoreClick = {
                                onAllSoundtrackClick?.invoke(seasonsState.items.selectedSeason?.number)
                            },
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp - TraktTheme.spacing.shadowClipSpace),
                        )
                    }

                    item {
                        ShowRelatedView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(show) },
                            ),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onClick = onShowClick,
                            onListClick = onNavigateToList,
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp),
                        )
                    }

                    item {
                        ShowListsView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(show) },
                            ),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onClick = onListClick ?: {},
                            onUserClick = onNavigateToUser,
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp),
                        )
                    }

                    item {
                        ShowTriviaView(
                            viewModel = koinViewModel(
                                parameters = { parametersOf(show.ids.trakt, MediaType.Show) },
                            ),
                            headerPadding = sectionPadding,
                            contentPadding = sectionPadding,
                            onVipClick = { onVipClick?.invoke(VipUpsellSource.Trivia) },
                            onTriviaClick = onTriviaClick ?: {},
                            onPersonLinkClick = onPersonLinkClick ?: {},
                            modifier = Modifier
                                .alpha(ratingAlphaMask)
                                .padding(top = 32.dp - TraktTheme.spacing.shadowClipSpace),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsRating(
    modifier: Modifier = Modifier,
    visible: Boolean,
    rating: UserRating?,
    loading: Boolean,
    onRatingDrag: (Boolean) -> Unit,
    onRatingClick: (Int) -> Unit,
    onRatingRemoveClick: () -> Unit,
    onFavoriteClick: () -> Unit,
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
                    favoriteLoading = loading,
                    favoriteVisible = true,
                    favorite = rating?.favorite == true,
                    onRatingDrag = {
                        animated = it
                        onRatingDrag(it)
                    },
                    onRatingClick = onRatingClick,
                    onRatingRemoveClick = onRatingRemoveClick,
                    onFavoriteClick = onFavoriteClick,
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

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun Preview() {
    TraktTheme {
        ShowDetailsContent(
            state = ShowDetailsState(
                show = PreviewData.show1,
            ),
        )
    }
}
