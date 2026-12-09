@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.summary.movies.features.sentiment

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Sentiments
import tv.trakt.trakt.common.model.Sentiments.Overall.Positive
import tv.trakt.trakt.core.summary.sentiment.MediaSentimentState
import tv.trakt.trakt.core.summary.sentiment.MediaSentimentViewModel
import tv.trakt.trakt.core.summary.sentiment.model.InsightsTab
import tv.trakt.trakt.core.summary.sentiment.model.MediaInsights
import tv.trakt.trakt.core.summary.ui.views.insights.DetailsMatchOnly
import tv.trakt.trakt.core.summary.ui.views.insights.DetailsSentiment
import tv.trakt.trakt.core.summary.ui.views.insights.DetailsSentimentSkeleton
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.extensions.isAtLeastLarge
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun MovieSentimentView(
    viewModel: MediaSentimentViewModel,
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onSentimentClick: (MediaInsights) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var visible by remember(state.user?.ids?.trakt) { mutableStateOf(true) }

    if (visible) {
        MovieSentimentContent(
            state = state,
            modifier = modifier,
            headerPadding = headerPadding,
            contentPadding = contentPadding,
            onCollapse = viewModel::setCollapsed,
            onNotAvailable = { visible = false },
            onSentimentClick = onSentimentClick,
        )
    }
}

@Composable
private fun MovieSentimentContent(
    state: MediaSentimentState,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onSentimentClick: (MediaInsights) -> Unit = {},
    onCollapse: (collapsed: Boolean) -> Unit = {},
    onNotAvailable: (() -> Unit)? = null,
) {
    val windowClass = currentWindowAdaptiveInfoV2().windowSizeClass
    var animateCollapse by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier
            .animateContentSize(
                animationSpec = if (animateCollapse) spring() else snap(),
            ),
    ) {
        TraktSectionHeader(
            title = stringResource(R.string.header_insights),
            chevron = false,
            collapsed = state.collapsed ?: false,
            onCollapseClick = {
                animateCollapse = true
                val current = (state.collapsed ?: false)
                onCollapse(!current)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(headerPadding)
                .onClick {
                    if (state.hasDrawer) {
                        onSentimentClick(state.insights())
                    }
                },
        )

        if (state.collapsed != true) {
            Crossfade(
                targetState = state.loading,
                animationSpec = tween(200),
                modifier = Modifier.padding(bottom = TraktTheme.spacing.shadowClipSpace),
            ) { loading ->
                val maxWidth = if (windowClass.isAtLeastLarge()) 0.45f else 1f
                when (loading) {
                    Idle, Loading -> {
                        DetailsSentimentSkeleton(
                            modifier = Modifier
                                .fillMaxWidth(maxWidth)
                                .padding(contentPadding),
                        )
                    }

                    Done -> {
                        val match = state.insightsMatch
                        when {
                            state.hasInsights -> {
                                DetailsSentiment(
                                    vip = state.user?.isAnyVip == true,
                                    sentiments = state.sentiment,
                                    realityCheck = state.realityCheck,
                                    documentaryCheck = state.documentaryCheck,
                                    match = match,
                                    modifier = Modifier
                                        .fillMaxWidth(maxWidth)
                                        .padding(contentPadding)
                                        .onClick {
                                            onSentimentClick(state.insights())
                                        },
                                    onRealityCheckClick = {
                                        onSentimentClick(state.insights(InsightsTab.RealityCheck))
                                    },
                                    onMatchClick = {
                                        onSentimentClick(state.insights(InsightsTab.Match))
                                    },
                                )
                            }

                            match != null -> {
                                DetailsMatchOnly(
                                    match = match,
                                    modifier = Modifier
                                        .fillMaxWidth(maxWidth)
                                        .padding(contentPadding)
                                        .onClick(enabled = state.hasDrawer) {
                                            onSentimentClick(state.insights())
                                        },
                                )
                            }

                            else -> {
                                onNotAvailable?.invoke()
                            }
                        }
                    }
                }
            }
        }
    }
}

// -- Previews --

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
            MovieSentimentContent(
                state = MediaSentimentState(),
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
            MovieSentimentContent(
                state = MediaSentimentState(
                    sentiment = Sentiments(Positive),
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
            MovieSentimentContent(
                state = MediaSentimentState(
                    sentiment = Sentiments(Positive),
                    realityCheck = PreviewData.realityCheck,
                    loading = Done,
                ),
            )
        }
    }
}
