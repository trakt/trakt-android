@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.summary.lore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.core.user.SpoilerState
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.common.ui.composables.LocalSpoilerState
import tv.trakt.trakt.core.applinks.rememberAppLinkUriHandler
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.movies.ui.context.sheet.MovieContextSheet
import tv.trakt.trakt.core.shows.ui.context.sheet.ShowContextSheet
import tv.trakt.trakt.core.summary.lore.model.LoreMenuMedia
import tv.trakt.trakt.core.summary.lore.model.LoreTab
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.core.summary.lore.ui.LoreView
import tv.trakt.trakt.core.summary.lore.ui.PreviewFilmPart1
import tv.trakt.trakt.core.summary.lore.ui.PreviewLore
import tv.trakt.trakt.core.summary.lore.ui.PreviewLoreNotNeeded
import tv.trakt.trakt.core.summary.lore.ui.PreviewLoreWithShow
import tv.trakt.trakt.core.summary.lore.ui.PreviewLoreWithoutWatchFirst
import tv.trakt.trakt.core.summary.lore.ui.PreviewVipUser
import tv.trakt.trakt.core.summary.lore.ui.previewWatched
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun LoreScreen(
    viewModel: MediaLoreViewModel,
    mediaTitle: String,
    mediaImage: String?,
    mediaPoster: String?,
    onNavigateToPerson: (SlugId) -> Unit,
    onNavigateToMovie: (TraktId) -> Unit,
    onNavigateToShow: (TraktId) -> Unit,
    onNavigateToList: (CustomList) -> Unit,
    onNavigateVip: (VipUpsellSource) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val linkHandler = rememberAppLinkUriHandler(onPersonClick = onNavigateToPerson)

    CompositionLocalProvider(LocalUriHandler provides linkHandler) {
        LoreContent(
            state = state,
            mediaTitle = mediaTitle,
            mediaImage = mediaImage,
            mediaPoster = mediaPoster,
            onTabClick = viewModel::selectTab,
            onRevealClick = viewModel::onReveal,
            onVipClick = { onNavigateVip(state.upsellSource) },
            onVipSeen = viewModel::onUpsellSeen,
            onTitleClick = { title ->
                when (title.type) {
                    MediaType.Show -> onNavigateToShow(title.id)
                    MediaType.Movie, MediaType.Season, MediaType.Episode -> onNavigateToMovie(title.id)
                }
            },
            onTitleMoreClick = viewModel::openMenu,
            onBackClick = onNavigateBack,
        )
    }

    MovieContextSheet(
        shareSource = "movie-lore-menu",
        movie = (state.menu as? LoreMenuMedia.Movie)?.movie,
        onListClick = onNavigateToList,
        onDismiss = viewModel::closeMenu,
    )

    ShowContextSheet(
        shareSource = "movie-lore-menu",
        show = (state.menu as? LoreMenuMedia.Show)?.show,
        onListClick = onNavigateToList,
        onDismiss = viewModel::closeMenu,
    )
}

@Composable
private fun LoreContent(
    state: MediaLoreState,
    mediaTitle: String,
    mediaImage: String?,
    mediaPoster: String? = null,
    onTabClick: (LoreTab) -> Unit = {},
    onRevealClick: () -> Unit = {},
    onVipClick: () -> Unit = {},
    onVipSeen: () -> Unit = {},
    onTitleClick: (LoreTitle) -> Unit = {},
    onTitleMoreClick: (LoreTitle) -> Unit = {},
    onBackClick: () -> Unit = {},
) {
    val scrollState = rememberScrollState()

    val contentPadding = PaddingValues(
        start = TraktTheme.spacing.mainPageHorizontalSpace,
        end = TraktTheme.spacing.mainPageHorizontalSpace,
        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
        bottom = WindowInsets.navigationBars.asPaddingValues()
            .calculateBottomPadding()
            .plus(TraktTheme.size.navigationBarHeight)
            .plus(TraktTheme.spacing.mainPageBottomSpace),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        ScrollableBackdropImage(
            scrollState = scrollState,
            imageUrl = mediaImage,
            imageAlpha = 0.55F,
        )

        Column(
            verticalArrangement = spacedBy(4.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(
                    state = scrollState,
                    overscrollEffect = null,
                )
                .padding(contentPadding),
        ) {
            TitleBar(
                mediaTitle = mediaTitle,
                modifier = Modifier.onClick { onBackClick() },
            )

            LoreView(
                state = state,
                mediaTitle = mediaTitle,
                mediaPoster = mediaPoster,
                onTabClick = onTabClick,
                onRevealClick = onRevealClick,
                onVipClick = onVipClick,
                onVipSeen = onVipSeen,
                onTitleClick = onTitleClick,
                onTitleMoreClick = onTitleMoreClick,
            )
        }
    }
}

@Composable
private fun TitleBar(
    mediaTitle: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(TraktTheme.size.titleBarHeight)
            .graphicsLayer { translationX = -2.dp.toPx() },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back_arrow),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
        )
        TraktHeader(
            title = stringResource(R.string.button_text_before_you_watch),
            subtitle = mediaTitle,
        )
    }
}

@Composable
private fun LorePreviewContent(
    state: MediaLoreState,
    mediaTitle: String = "Dune: Part Two",
) {
    TraktThemePreview {
        LoreContent(
            state = state,
            mediaTitle = mediaTitle,
            mediaImage = null,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun SetupNothingWatchedPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLore,
            user = PreviewData.user1,
            watched = LoreWatched.None,
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun SetupPartiallyWatchedPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            mediaType = MediaType.Show,
            enabled = true,
            lore = PreviewLoreWithShow,
            user = PreviewData.user1,
            watched = previewWatched(PreviewFilmPart1),
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun SetupCaughtUpPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLore,
            user = PreviewData.user1,
            watched = previewWatched(PreviewFilmPart1),
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun SetupHistoryLoadingPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLore,
            user = PreviewData.user1,
            watched = null,
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun SetupSignedOutPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLore,
            user = null,
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun SetupNotNeededPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLoreNotNeeded,
            user = PreviewData.user1,
            watched = LoreWatched.None,
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun SetupWithoutWatchFirstPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLoreWithoutWatchFirst,
            user = PreviewData.user1,
            watched = previewWatched(PreviewFilmPart1),
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun LoreTabPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLore,
            user = PreviewVipUser,
            watched = previewWatched(PreviewFilmPart1),
            tab = LoreTab.Lore,
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun LoreTabSpoilersHiddenPreview() {
    CompositionLocalProvider(LocalSpoilerState provides SpoilerState(enabled = true)) {
        LorePreviewContent(
            state = MediaLoreState(
                mediaType = MediaType.Show,
                enabled = true,
                lore = PreviewLoreWithShow,
                user = PreviewVipUser,
                watched = LoreWatched.None,
                tab = LoreTab.Lore,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun LoreTabEmptyPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLore.copy(
                lore = persistentListOf(),
                previously = persistentListOf(),
            ),
            user = PreviewVipUser,
            watched = LoreWatched.None,
            tab = LoreTab.Lore,
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun LoreTabLockedPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            enabled = true,
            lore = PreviewLore.copy(
                locked = MediaLore.Locked(lore = 3, previously = 1),
                lore = persistentListOf(),
                previously = persistentListOf(),
            ),
            user = PreviewData.user1,
            watched = LoreWatched.None,
            tab = LoreTab.Lore,
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun LoreTabLockedSignedOutPreview() {
    LorePreviewContent(
        state = MediaLoreState(
            mediaType = MediaType.Show,
            enabled = true,
            lore = PreviewLoreWithShow.copy(
                locked = MediaLore.Locked(lore = 2, previously = 2),
                lore = persistentListOf(),
                previously = persistentListOf(),
            ),
            user = null,
            tab = LoreTab.Lore,
        ),
        mediaTitle = "Dune: Prophecy",
    )
}
