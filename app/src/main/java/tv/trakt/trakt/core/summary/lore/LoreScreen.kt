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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.core.applinks.rememberAppLinkUriHandler
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.summary.lore.model.LoreTab
import tv.trakt.trakt.core.summary.lore.ui.LoreView
import tv.trakt.trakt.core.summary.lore.ui.PreviewLore
import tv.trakt.trakt.helpers.SimpleScrollConnection
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun LoreScreen(
    viewModel: MediaLoreViewModel,
    mediaTitle: String,
    mediaImage: String?,
    onNavigateToPerson: (SlugId) -> Unit,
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
            onTabClick = viewModel::selectTab,
            onRevealClick = viewModel::onReveal,
            onVipClick = { onNavigateVip(state.upsellSource) },
            onVipSeen = viewModel::onUpsellSeen,
            onBackClick = onNavigateBack,
        )
    }
}

@Composable
private fun LoreContent(
    state: MediaLoreState,
    mediaTitle: String,
    mediaImage: String?,
    onTabClick: (LoreTab) -> Unit = {},
    onRevealClick: () -> Unit = {},
    onVipClick: () -> Unit = {},
    onVipSeen: () -> Unit = {},
    onBackClick: () -> Unit = {},
) {
    val scrollConnection = rememberSaveable(saver = SimpleScrollConnection.Saver) {
        SimpleScrollConnection()
    }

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
            .background(TraktTheme.colors.backgroundPrimary)
            .nestedScroll(scrollConnection),
    ) {
        ScrollableBackdropImage(
            translation = scrollConnection.resultOffset,
            imageUrl = mediaImage,
        )

        Column(
            verticalArrangement = spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(
                    state = rememberScrollState(),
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
                onTabClick = onTabClick,
                onRevealClick = onRevealClick,
                onVipClick = onVipClick,
                onVipSeen = onVipSeen,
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

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        LoreContent(
            state = MediaLoreState(
                enabled = true,
                lore = PreviewLore,
                user = PreviewData.user1,
            ),
            mediaTitle = "Dune: Part Two",
            mediaImage = null,
        )
    }
}
