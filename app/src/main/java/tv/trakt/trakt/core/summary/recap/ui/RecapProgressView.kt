package tv.trakt.trakt.core.summary.recap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.durationFormat
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.core.summary.recap.model.CaughtUp
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme
import kotlin.math.ceil

private val ProgressBarHeight = 6.dp
private const val WORDS_PER_MINUTE = 200

@Composable
internal fun RecapProgressView(
    caughtUp: CaughtUp,
    recap: SeasonRecap,
    modifier: Modifier = Modifier,
) {
    val covered = caughtUp.seasons.filter { it.number <= caughtUp.season }
    val nextSeason = caughtUp.nextSeason
    val readingMinutes = remember(recap) { recap.readingMinutes() }

    Column(
        verticalArrangement = spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowSmall, DefaultCardShape)
            .background(TraktTheme.colors.panelCardContainer, DefaultCardShape)
            .padding(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.text_recap_story_progress, covered.size, caughtUp.seasons.size),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                modifier = Modifier.weight(1F, fill = false),
            )
            Text(
                text = stringResource(
                    R.string.text_recap_story_stats,
                    covered.sumOf { it.episodes },
                    readingMinutes.durationFormat(),
                ).replace("·", "•"),
                maxLines = 1,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.meta,
                modifier = Modifier.padding(start = 16.dp),
            )
        }

        Row(
            horizontalArrangement = spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(ProgressBarHeight),
        ) {
            caughtUp.seasons.forEach { season ->
                Box(
                    modifier = Modifier
                        .weight(1F)
                        .height(ProgressBarHeight)
                        .clip(RoundedCornerShape(100))
                        .background(
                            when {
                                season.number <= caughtUp.season -> TraktTheme.colors.accent
                                else -> TraktTheme.colors.chipContainer
                            },
                        ),
                )
            }
        }

        nextSeason?.let {
            Text(
                text = stringResource(R.string.text_recap_story_not_covered, it),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.meta,
            )
        }
    }
}

private fun SeasonRecap.readingMinutes(): Long {
    val words = (listOf(summary) + keyPoints + lines.map { it.text })
        .sumOf { text -> text.split(Regex("\\s+")).count { it.isNotBlank() } }
    return maxOf(1, ceil(words / WORDS_PER_MINUTE.toDouble()).toLong())
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        RecapProgressView(
            caughtUp = RecapPreviewData.caughtUp,
            recap = RecapPreviewData.recap,
        )
    }
}
