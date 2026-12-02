package tv.trakt.trakt.core.home.sections.monthreview

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val BannerShape = DefaultCardShape
private val BannerHeight = 72.dp
private val TouchTargetSize = 42.dp
private val PosterWidth = 32.dp
private val PosterHeight = 48.dp
private val PosterStep = 12.dp
private val PosterTiltDegrees = 8F
private val PosterShape = RoundedCornerShape(8.dp)

@Composable
internal fun HomeMonthReviewView(
    month: YearMonth,
    posters: ImmutableList<String>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onDismissClick: () -> Unit = {},
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }
    val monthName = remember(locale, month) {
        month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            .replaceFirstChar { it.titlecase(locale) }
    }
    val kicker = stringResource(R.string.button_text_month_in_review, monthName)
        .uppercase(locale)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = BannerHeight)
            .shadow(TraktTheme.colors.shadowDefault, BannerShape)
            .background(TraktTheme.colors.dialogContainer, BannerShape)
            .clip(BannerShape),
    ) {
        Row(
            horizontalArrangement = spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1F)
                .fillMaxHeight()
                .onClick(onClick = onClick)
                .padding(start = 20.dp),
        ) {
            PosterFan(posters = posters)

            Column(
                verticalArrangement = spacedBy(2.dp),
                modifier = Modifier.weight(1F),
            ) {
                Text(
                    text = kicker,
                    color = when {
                        TraktTheme.colors.isLight -> TraktTheme.colors.accent
                        else -> TraktTheme.colors.accentPalette.shade400
                    },
                    style = TraktTheme.typography.heading6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.mir_strip_title),
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.paragraphSmall.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(end = 2.dp)
                .size(TouchTargetSize)
                .onClick(onClick = onDismissClick),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PosterFan(
    posters: ImmutableList<String>,
    modifier: Modifier = Modifier,
) {
    if (posters.isEmpty()) return

    val context = LocalContext.current
    val centerIndex = (posters.size - 1) / 2F

    Box(
        modifier = modifier
            .size(
                width = PosterWidth + PosterStep * (posters.size - 1),
                height = PosterHeight,
            ),
    ) {
        posters.forEachIndexed { index, url ->
            AsyncImage(
                model = remember(url) {
                    ImageRequest.Builder(context)
                        .data(url)
                        .crossfade(true)
                        .build()
                },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .offset(x = PosterStep * index)
                    .size(width = PosterWidth, height = PosterHeight)
                    .graphicsLayer {
                        rotationZ = (index - centerIndex) * PosterTiltDegrees
                        transformOrigin = TransformOrigin(0.5F, 1F)
                    }
                    .clip(PosterShape),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        HomeMonthReviewView(
            month = YearMonth.of(2026, 9),
            posters = persistentListOf(
                "https://media.trakt.tv/movies/1/medium/poster.webp",
                "https://media.trakt.tv/movies/2/medium/poster.webp",
                "https://media.trakt.tv/movies/3/medium/poster.webp",
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}
