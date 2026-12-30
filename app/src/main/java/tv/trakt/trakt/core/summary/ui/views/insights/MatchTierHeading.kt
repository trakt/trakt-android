package tv.trakt.trakt.core.summary.ui.views.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W700
import androidx.compose.ui.text.style.TextAlign.Companion.Center
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.model.MediaMatch
import tv.trakt.trakt.common.ui.theme.colors.Orange300
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val HeadingTextGap = 1.dp
private val LadderGap = 4.dp
private val LadderBarHeight = 6.dp
private val LadderBarCorner = 4.dp

internal enum class MatchTierHeadingSize {
    Small,
    Card,
    Drawer,
}

@Composable
internal fun MatchTierHeading(
    score: Int?,
    kind: MediaMatch.Kind,
    modifier: Modifier = Modifier,
    headline: String? = null,
    size: MatchTierHeadingSize = MatchTierHeadingSize.Card,
) {
    val tier = MatchTier.of(score, kind)

    Column(
        verticalArrangement = spacedBy(HeadingTextGap),
        modifier = modifier,
    ) {
        if (tier == null) {
            Text(
                text = stringResource(R.string.text_match_not_enough_data),
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W700),
            )
        } else {
            if (kind == MediaMatch.Kind.Hype) {
                Text(
                    text = stringResource(R.string.text_match_unreleased).uppercase(),
                    color = Orange300,
                    style = TraktTheme.typography.meta.copy(
                        fontWeight = W700,
                        letterSpacing = 0.12.em,
                    ),
                )
            }

            Text(
                text = stringResource(tier.labelRes(kind)),
                color = tier.color(kind),
                style = when (size) {
                    MatchTierHeadingSize.Small -> TraktTheme.typography.heading6.copy(fontSize = 13.sp)
                    MatchTierHeadingSize.Card -> TraktTheme.typography.heading5.copy(fontSize = 15.sp)
                    MatchTierHeadingSize.Drawer -> TraktTheme.typography.heading3
                },
            )

            if (headline != null) {
                Text(
                    text = headline,
                    color = TraktTheme.colors.textSecondary,
                    style = when (size) {
                        MatchTierHeadingSize.Small -> TraktTheme.typography.paragraphSmaller.copy(fontSize = 12.sp)
                        MatchTierHeadingSize.Card, MatchTierHeadingSize.Drawer -> TraktTheme.typography.paragraphSmall
                    },
                )
            }
        }
    }
}

@Composable
internal fun MatchTierLadder(
    score: Int?,
    kind: MediaMatch.Kind,
    modifier: Modifier = Modifier,
) {
    val current = MatchTier.of(score, kind)
    val trackColor = TraktTheme.colors.textSecondary.copy(alpha = 0.18F)

    Row(
        horizontalArrangement = spacedBy(LadderGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        MatchTier.entriesFor(kind).forEach { tier ->
            val isCurrent = tier == current
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(LadderGap),
                modifier = Modifier.weight(1F),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(LadderBarHeight)
                        .background(
                            color = if (isCurrent) tier.color(kind) else trackColor,
                            shape = RoundedCornerShape(LadderBarCorner),
                        ),
                ) {}
                Text(
                    text = stringResource(tier.labelRes(kind)),
                    color = if (isCurrent) TraktTheme.colors.textPrimary else TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.meta.copy(
                        fontWeight = if (isCurrent) W700 else null,
                    ),
                    textAlign = Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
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
            MatchTierHeading(score = 82, kind = MediaMatch.Kind.Match, headline = "Heist is your thing.")
            MatchTierLadder(score = 82, kind = MediaMatch.Kind.Match)
            MatchTierHeading(
                score = 64,
                kind = MediaMatch.Kind.Match,
                headline = "Crime is your thing.",
                size = MatchTierHeadingSize.Small,
            )
            MatchTierHeading(
                score = 90,
                kind = MediaMatch.Kind.Hype,
                headline = "You rated Dune 9/10.",
                size = MatchTierHeadingSize.Drawer,
            )
            MatchTierLadder(score = 90, kind = MediaMatch.Kind.Hype)
            MatchTierHeading(
                score = 18,
                kind = MediaMatch.Kind.Match,
                headline = "Heist is a stretch for you.",
            )
            MatchTierLadder(score = 18, kind = MediaMatch.Kind.Match)
            MatchTierHeading(score = 5, kind = MediaMatch.Kind.Match)
            MatchTierLadder(score = 5, kind = MediaMatch.Kind.Match)
            MatchTierHeading(score = null, kind = MediaMatch.Kind.Match)
        }
    }
}
