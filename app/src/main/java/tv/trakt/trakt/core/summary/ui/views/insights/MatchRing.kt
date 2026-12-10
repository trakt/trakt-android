package tv.trakt.trakt.core.summary.ui.views.insights

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.model.MediaMatch
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import kotlin.math.cos
import kotlin.math.sin

private const val HEAD_STROKE_SCALE = 1.2F
private const val SWEEP_DURATION_MS = 800
private val HeadHalo = 2.dp
private val HeadColor = Color(0xFFFCFBFE)

@Immutable
internal data class InsightsMatch(
    val score: Int?,
    val kind: MediaMatch.Kind,
    val avatarUrl: String?,
)

internal enum class MatchRingSize(
    val ring: Dp,
    val stroke: Dp,
    val avatarGap: Dp,
) {
    Card(44.dp, 4.dp, 4.dp),
    Drawer(96.dp, 6.dp, 6.dp),
}

@Composable
internal fun MatchRing(
    score: Int?,
    kind: MediaMatch.Kind,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: MatchRingSize = MatchRingSize.Card,
) {
    val tier = MatchTier.of(score, kind)
    val trackColor = TraktTheme.colors.textSecondary.copy(alpha = 0.18F)
    val tierColor = tier?.color(kind)
    val targetSweep = tier?.sweep ?: 0F
    val animate = size == MatchRingSize.Drawer && !LocalInspectionMode.current
    val sweep = remember { Animatable(if (animate) 0F else targetSweep) }

    LaunchedEffect(targetSweep) {
        if (animate) {
            sweep.animateTo(targetSweep, tween(SWEEP_DURATION_MS, easing = FastOutSlowInEasing))
        } else {
            sweep.snapTo(targetSweep)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size.ring),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.stroke.toPx()
            val radius = (this.size.minDimension - stroke) / 2
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2, radius * 2)

            drawCircle(
                color = trackColor,
                radius = radius,
                style = Stroke(width = stroke),
            )

            if (tier == null || tierColor == null) return@Canvas

            val sweepAngle = 360F * sweep.value
            drawArc(
                color = tierColor,
                startAngle = -90F,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            val headAngle = Math.toRadians((sweepAngle - 90F).toDouble())
            val head = Offset(
                x = center.x + radius * cos(headAngle).toFloat(),
                y = center.y + radius * sin(headAngle).toFloat(),
            )
            val headRadius = stroke * HEAD_STROKE_SCALE / 2
            drawCircle(
                color = tierColor,
                radius = headRadius + HeadHalo.toPx(),
                center = head,
            )
            drawCircle(
                color = HeadColor,
                radius = headRadius,
                center = head,
            )
        }

        AsyncImage(
            model = avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(R.drawable.ic_person_placeholder),
            error = painterResource(R.drawable.ic_person_placeholder),
            fallback = painterResource(R.drawable.ic_person_placeholder),
            modifier = Modifier
                .fillMaxSize()
                .padding(size.stroke + size.avatarGap)
                .clip(CircleShape),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Column(
            verticalArrangement = spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(95, 75, 50, 20, 5, null).forEach { score ->
                    MatchRing(score = score, kind = MediaMatch.Kind.Match, avatarUrl = null)
                }
            }
            Row(
                horizontalArrangement = spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(90, 75, 50, 20, null).forEach { score ->
                    MatchRing(score = score, kind = MediaMatch.Kind.Hype, avatarUrl = null)
                }
            }
            Row(
                horizontalArrangement = spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MatchRing(
                    score = 95,
                    kind = MediaMatch.Kind.Match,
                    avatarUrl = null,
                    size = MatchRingSize.Drawer,
                )
                MatchRing(
                    score = 50,
                    kind = MediaMatch.Kind.Hype,
                    avatarUrl = null,
                    size = MatchRingSize.Drawer,
                )
            }
        }
    }
}
