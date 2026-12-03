package tv.trakt.trakt.core.summary.ui.views.insights

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.model.MediaMatch
import tv.trakt.trakt.common.ui.theme.colors.Purple400
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.ProgressRing
import tv.trakt.trakt.ui.theme.TraktTheme

private val BadgeSize = 16.dp
private val BadgeOffset = 0.dp

@Immutable
internal data class InsightsMatch(
    val score: Int?,
    val avatarUrl: String?,
)

internal enum class MatchRingSize(
    val ring: Dp,
    val fontSize: TextUnit,
) {
    Card(44.dp, 11.sp),
    Drawer(56.dp, 15.sp),
}

@Composable
internal fun MatchRing(
    score: Int?,
    modifier: Modifier = Modifier,
    size: MatchRingSize = MatchRingSize.Card,
    badge: (@Composable () -> Unit)? = null,
) {
    val valueColor = when {
        score != null && score < MediaMatch.LOW_THRESHOLD -> TraktTheme.colors.textSecondary
        else -> Purple400
    }

    ProgressRing(
        progress = score?.let { it / 100F },
        color = valueColor,
        size = size.ring,
        modifier = modifier,
    ) {
        Text(
            text = buildAnnotatedString {
                if (score == null) {
                    append("-")
                } else {
                    append(score.toString())
                    withStyle(SpanStyle(fontSize = 0.75.em)) {
                        append("%")
                    }
                }
            },
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.heading6.copy(
                fontSize = size.fontSize,
                lineHeight = size.fontSize,
            ),
        )

        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = BadgeOffset, y = BadgeOffset)
                    .size(BadgeSize),
            ) {
                badge()
            }
        }
    }
}

@Composable
internal fun MatchAvatar(
    avatarUrl: String?,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = avatarUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        placeholder = painterResource(R.drawable.ic_person_placeholder),
        error = painterResource(R.drawable.ic_person_placeholder),
        fallback = painterResource(R.drawable.ic_person_placeholder),
        modifier = modifier
            .size(BadgeSize)
            .clip(CircleShape),
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Row(
            horizontalArrangement = spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            MatchRing(score = 87, badge = { MatchAvatar(avatarUrl = null) })
            MatchRing(score = 25)
            MatchRing(score = null, badge = { MatchAvatar(avatarUrl = null) })
            MatchRing(score = 64, size = MatchRingSize.Drawer)
        }
    }
}
