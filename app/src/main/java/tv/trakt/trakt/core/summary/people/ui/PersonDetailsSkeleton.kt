package tv.trakt.trakt.core.summary.people.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.ui.theme.colors.Shade700
import tv.trakt.trakt.core.summary.people.ListLoadingView
import tv.trakt.trakt.core.summary.people.OVERVIEW_COLLAPSED_LINES
import tv.trakt.trakt.core.summary.ui.header.DetailsHeader
import tv.trakt.trakt.core.summary.ui.header.poster.DetailsHeaderPoster
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.ui.theme.TraktTheme

private val LineShape = RoundedCornerShape(100)
private val LineHeight = 14.dp
private val OverviewLineHeight = 12.dp
private val OverviewLineSpace = 6.dp
private const val OVERVIEW_LAST_LINE_WIDTH = 0.6F

@Composable
internal fun PersonDetailsSkeleton(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    sectionPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
) {
    val shimmerColor = rememberShimmerColor()

    Column(
        verticalArrangement = spacedBy(24.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState(), enabled = false, overscrollEffect = null)
            .padding(contentPadding),
    ) {
        DetailsHeader(
            poster = {
                DetailsHeaderPoster(
                    imageUrl = null,
                    imagePlaceholderUrl = null,
                    accentColor = Shade700,
                    loading = true,
                    creditsCount = null,
                    playsCount = null,
                    watched = false,
                    watching = false,
                    personImdb = null,
                    onBackClick = onBackClick,
                    onWatchedClick = {},
                )
            },
            title = {
                Column(
                    horizontalAlignment = CenterHorizontally,
                    verticalArrangement = spacedBy(10.dp),
                ) {
                    SkeletonLine(
                        color = shimmerColor,
                        height = 24.dp,
                        modifier = Modifier.width(200.dp),
                    )
                    SkeletonLine(
                        color = shimmerColor,
                        modifier = Modifier.width(88.dp),
                    )
                }
            },
        )

        PersonOverviewSkeleton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sectionPadding),
        )

        ListLoadingView(contentPadding = sectionPadding)
    }
}

@Composable
internal fun PersonOverviewSkeleton(modifier: Modifier = Modifier) {
    val shimmerColor = rememberShimmerColor()

    Column(
        verticalArrangement = spacedBy(OverviewLineSpace),
        modifier = modifier,
    ) {
        repeat(OVERVIEW_COLLAPSED_LINES) { index ->
            val isLast = index == OVERVIEW_COLLAPSED_LINES - 1
            SkeletonLine(
                color = shimmerColor,
                height = OverviewLineHeight,
                modifier = Modifier.fillMaxWidth(if (isLast) OVERVIEW_LAST_LINE_WIDTH else 1F),
            )
        }
    }
}

@Composable
private fun SkeletonLine(
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = LineHeight,
) {
    Box(
        modifier = modifier
            .height(height)
            .background(color, LineShape),
    )
}

@Composable
private fun rememberShimmerColor(): Color {
    val color by rememberInfiniteTransition(label = "personSkeleton")
        .animateColor(
            initialValue = TraktTheme.colors.skeletonContainer,
            targetValue = TraktTheme.colors.skeletonShimmer,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "personSkeletonColor",
        )
    return color
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        PersonDetailsSkeleton(
            onBackClick = {},
            sectionPadding = PaddingValues(horizontal = 16.dp),
        )
    }
}
