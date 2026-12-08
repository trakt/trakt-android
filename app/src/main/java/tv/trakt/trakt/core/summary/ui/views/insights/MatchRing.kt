package tv.trakt.trakt.core.summary.ui.views.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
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

private const val HEAD_STROKE_SCALE = 1.5F
private const val HEAD_HALO_ALPHA = 0.45F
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
    Card(44.dp, 4.dp, 3.dp),
    Drawer(96.dp, 6.dp, 4.dp),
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

            val sweepAngle = 360F * tier.sweep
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
                color = tierColor.copy(alpha = HEAD_HALO_ALPHA),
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
        Row(
            horizontalArrangement = spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            MatchRing(score = 95, kind = MediaMatch.Kind.Match, avatarUrl = null)
            MatchRing(score = 75, kind = MediaMatch.Kind.Match, avatarUrl = null)
            MatchRing(score = 50, kind = MediaMatch.Kind.Match, avatarUrl = null)
            MatchRing(score = 20, kind = MediaMatch.Kind.Match, avatarUrl = null)
            MatchRing(score = null, kind = MediaMatch.Kind.Match, avatarUrl = null)
            MatchRing(
                score = 88,
                kind = MediaMatch.Kind.Hype,
                avatarUrl = null,
                size = MatchRingSize.Drawer,
            )
        }
    }
}
