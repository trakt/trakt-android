package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private val PageSpacing = 12.dp
private val NextCardPeek = 80.dp

@Composable
internal fun LoreWorldView(
    points: List<String>,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.header_movie_lore_world),
) {
    val pagerState = rememberPagerState { points.size }
    val density = LocalDensity.current
    var tallestCard by remember(points) { mutableIntStateOf(0) }
    val isPaged = points.size > 1
    val gutter = TraktTheme.spacing.mainPageHorizontalSpace

    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
        ) {
            TraktHeader(
                title = title,
                modifier = Modifier.weight(1F),
            )

            if (isPaged) {
                LorePageIndicator(
                    pageCount = points.size,
                    currentPage = pagerState.currentPage,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            pageSpacing = PageSpacing,
            contentPadding = PaddingValues(
                start = gutter,
                end = gutter + if (isPaged) NextCardPeek else 0.dp,
            ),
            beyondViewportPageCount = points.size,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.layout { measurable, constraints ->
                val bleed = gutter.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(maxWidth = constraints.maxWidth + bleed * 2),
                )
                layout(constraints.maxWidth, placeable.height) {
                    placeable.place(-bleed, 0)
                }
            },
        ) { page ->
            LoreWorldCard(
                number = page + 1,
                text = points[page],
                modifier = Modifier
                    .heightIn(min = with(density) { tallestCard.toDp() })
                    .onSizeChanged { tallestCard = maxOf(tallestCard, it.height) },
            )
        }
    }
}

@Composable
private fun LoreWorldCard(
    number: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = spacedBy(3.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, DefaultCardShape)
            .background(TraktTheme.colors.panelCardContainer, DefaultCardShape)
            .padding(
                horizontal = 16.dp,
                vertical = 16.dp,
            ),
    ) {
        Text(
            text = number.toString().padStart(2, '0'),
            color = when {
                TraktTheme.colors.isLight -> TraktTheme.colors.accent
                else -> TraktTheme.colors.accentPalette.shade400
            },
            style = TraktTheme.typography.heading3,
        )
        LoreMarkdown(
            text = text,
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.paragraphSmaller
                .copy(
                    lineHeight = 1.3.em,
                ),
        )
    }
}

@Composable
private fun LorePageIndicator(
    pageCount: Int,
    currentPage: Int,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(4.dp),
    ) {
        repeat(pageCount) { page ->
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(
                        TraktTheme.colors.textPrimary.copy(
                            alpha = if (page == currentPage) 1F else 0.35F,
                        ),
                    ),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        LoreWorldView(
            points = persistentListOf(
                "Panem is a nation divided into a wealthy Capitol and twelve poorer Districts.",
                "The Hunger Games are an annual televised fight to the death, held as punishment for a past rebellion.",
                "Tributes are chosen by lottery from each District.",
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun SinglePointPreview() {
    TraktThemePreview {
        LoreWorldView(
            points = persistentListOf("Arrakis is the only source of the spice melange."),
            modifier = Modifier.padding(16.dp),
        )
    }
}
