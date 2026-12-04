package tv.trakt.trakt.core.summary.recap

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
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.core.applinks.rememberAppLinkUriHandler
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.summary.recap.model.RecapTab
import tv.trakt.trakt.core.summary.recap.ui.RecapView
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun RecapScreen(
    viewModel: SeasonRecapViewModel,
    showTitle: String,
    showImage: String?,
    onNavigateToPerson: (SlugId) -> Unit,
    onNavigateVip: (VipUpsellSource) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val linkHandler = rememberAppLinkUriHandler(onPersonClick = onNavigateToPerson)

    CompositionLocalProvider(LocalUriHandler provides linkHandler) {
        RecapContent(
            state = state,
            showTitle = showTitle,
            showImage = showImage,
            onTabClick = viewModel::selectTab,
            onChapterOpen = viewModel::onChapterOpen,
            onPersonClick = onNavigateToPerson,
            onVipClick = { onNavigateVip(VipUpsellSource.SeasonRecap) },
            onVipSeen = viewModel::onUpsellSeen,
            onBackClick = onNavigateBack,
        )
    }
}

@Composable
private fun RecapContent(
    state: SeasonRecapState,
    showTitle: String,
    showImage: String?,
    onTabClick: (RecapTab) -> Unit,
    onChapterOpen: () -> Unit,
    onPersonClick: (SlugId) -> Unit,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
    onBackClick: () -> Unit,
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
            imageUrl = showImage,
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
                showTitle = showTitle,
                modifier = Modifier.onClick { onBackClick() },
            )

            RecapView(
                state = state,
                onTabClick = onTabClick,
                onChapterOpen = onChapterOpen,
                onPersonClick = onPersonClick,
                onVipClick = onVipClick,
                onVipSeen = onVipSeen,
            )
        }
    }
}

@Composable
private fun TitleBar(
    showTitle: String,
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
            title = stringResource(R.string.header_season_recap, showTitle),
        )
    }
}
