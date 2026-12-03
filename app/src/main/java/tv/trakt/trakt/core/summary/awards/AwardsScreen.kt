package tv.trakt.trakt.core.summary.awards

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.core.summary.awards.ui.AwardsView
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun AwardsScreen(
    viewModel: AwardsViewModel,
    mediaTitle: String,
    mediaImage: String?,
    onNavigateToPerson: (SlugId) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AwardsContent(
        state = state,
        mediaTitle = mediaTitle,
        mediaImage = mediaImage,
        onPersonClick = onNavigateToPerson,
        onBackClick = onNavigateBack,
    )
}

@Composable
private fun AwardsContent(
    state: AwardsState,
    mediaTitle: String,
    mediaImage: String?,
    onPersonClick: (SlugId) -> Unit,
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
            imageUrl = mediaImage,
            imageAlpha = 0.65F,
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

            AwardsView(
                groups = state.groups,
                onPersonClick = onPersonClick,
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
            title = stringResource(R.string.header_smart_list_awards),
            subtitle = mediaTitle,
        )
    }
}
