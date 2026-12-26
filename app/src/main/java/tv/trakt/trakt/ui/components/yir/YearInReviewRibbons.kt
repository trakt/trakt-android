package tv.trakt.trakt.ui.components.yir

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.ui.theme.colors.Shade930
import tv.trakt.trakt.helpers.extensions.rememberAnimationsDisabled
import tv.trakt.trakt.ui.theme.TraktTheme
import kotlin.math.ceil
import tv.trakt.trakt.R as AppR

private const val BACKGROUND_ACCENT_TINT = 0.15F
private val BackgroundBottom = Shade930
private val PosterShape = RoundedCornerShape(12.dp)
private val DotColor = Color.White.copy(alpha = 0.07F)
private val DotSpacing = 14.dp
private val DotSize = 1.5.dp

internal const val POSTER_RATIO = 1200F / 1680F
private const val RIBBON_ROTATION = -6F
private const val RIBBON_CYCLE_MILLIS = 200_000

private data class Poster(
    @param:DrawableRes val drawable: Int,
    val rotation: Float,
)

private val TopRibbon = persistentListOf(
    Poster(AppR.drawable.yir_anime_voyager, rotation = -4F),
    Poster(AppR.drawable.yir_critic, rotation = 2F),
    Poster(AppR.drawable.yir_weekend_marathoner, rotation = -1F),
    Poster(AppR.drawable.yir_omnivore, rotation = 3F),
)

private val BottomRibbon = persistentListOf(
    Poster(AppR.drawable.yir_opening_act, rotation = 2F),
    Poster(AppR.drawable.yir_cinephile, rotation = -3F),
    Poster(AppR.drawable.yir_loyalist, rotation = 1F),
    Poster(AppR.drawable.yir_comfort_rewatcher, rotation = -2F),
)

@Composable
internal fun Modifier.yearInReviewBackground(): Modifier {
    val top = lerp(BackgroundBottom, TraktTheme.colors.accent, BACKGROUND_ACCENT_TINT)
    return background(Brush.verticalGradient(listOf(top, BackgroundBottom)))
        .dotGrid()
}

private fun Modifier.dotGrid(): Modifier =
    drawWithCache {
        val spacing = DotSpacing.toPx()
        val columns = (size.width / spacing).toInt()
        val rows = (size.height / spacing).toInt()
        val inset = Offset(
            x = (size.width - columns * spacing) / 2F,
            y = (size.height - rows * spacing) / 2F,
        )
        val points = (0..rows).flatMap { row ->
            (0..columns).map { column ->
                inset + Offset(column * spacing, row * spacing)
            }
        }

        onDrawBehind {
            drawPoints(
                points = points,
                pointMode = PointMode.Points,
                color = DotColor,
                strokeWidth = DotSize.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }

// Masks the content to transparent so the background gradient and dots show through.
internal fun Modifier.alphaMask(brush: DrawScope.() -> Brush): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                brush = brush(),
                blendMode = BlendMode.DstIn,
            )
        }

@Composable
internal fun YearInReviewPosterRibbons(
    posterWidth: BoxWithConstraintsScope.() -> Dp,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    posterShape: RoundedCornerShape = PosterShape,
) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        val posterWidth = posterWidth()
        val posterSpacing = posterWidth * 0.08F
        val cycleWidth = (posterWidth + posterSpacing) * TopRibbon.size

        // Each ribbon must overhang both screen edges by one full cycle so the loop never shows a gap.
        val copies = ceil(maxWidth * 1.3F / cycleWidth).toInt() + 2

        val progress = rememberRibbonProgress(animated)

        Column(
            verticalArrangement = spacedBy(posterSpacing * 1.5F),
            modifier = Modifier.graphicsLayer {
                rotationZ = RIBBON_ROTATION
            },
        ) {
            PosterRibbon(
                posters = TopRibbon,
                copies = copies,
                posterWidth = posterWidth,
                posterShape = posterShape,
                spacing = posterSpacing,
                modifier = Modifier
                    .offset(x = posterWidth * 0.1F)
                    .graphicsLayer {
                        translationX = (progress() - 0.5F) * cycleWidth.toPx()
                    },
            )
            PosterRibbon(
                posters = BottomRibbon,
                copies = copies,
                posterWidth = posterWidth,
                posterShape = posterShape,
                spacing = posterSpacing,
                modifier = Modifier
                    .offset(x = -posterWidth * 0.25F)
                    .graphicsLayer {
                        translationX = (0.5F - progress()) * cycleWidth.toPx()
                    },
            )
        }
    }
}

@Composable
private fun rememberRibbonProgress(animated: Boolean): () -> Float {
    if (!animated || rememberAnimationsDisabled()) {
        return { 0.5F }
    }

    val progress = rememberInfiniteTransition(label = "ribbons").animateFloat(
        initialValue = 0F,
        targetValue = 1F,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = RIBBON_CYCLE_MILLIS,
                easing = LinearEasing,
            ),
        ),
        label = "ribbonsProgress",
    )
    return { progress.value }
}

@Composable
private fun PosterRibbon(
    posters: ImmutableList<Poster>,
    copies: Int,
    posterWidth: Dp,
    posterShape: RoundedCornerShape,
    spacing: Dp,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.wrapContentWidth(unbounded = true),
    ) {
        repeat(copies) {
            posters.forEach { poster ->
                AsyncImage(
                    model = poster.drawable,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(posterWidth)
                        .aspectRatio(POSTER_RATIO)
                        .graphicsLayer { rotationZ = poster.rotation }
                        .shadow(8.dp, posterShape)
                        .clip(posterShape),
                )
            }
        }
    }
}
