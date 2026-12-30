package tv.trakt.trakt.ui.components.yir

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.Config.YEAR_IN_REVIEW_YEAR
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.model.SeasonalTheme

private const val FADE_WIDTH = 0.5F
private const val FADE_SLOPE = 0.33F

private val BannerHeight = 56.dp
private val Shape = RoundedCornerShape(22.dp)

@Composable
internal fun YearInReviewCompactBanner(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Box(
        modifier = modifier
            .height(BannerHeight)
            .shadow(TraktTheme.colors.shadowDefault, Shape)
            .clip(Shape)
            .yearInReviewBackground()
            .onClick(onClick = onClick),
    ) {
        YearInReviewPosterRibbons(
            posterWidth = { maxHeight * 0.6F * POSTER_RATIO },
            posterShape = RoundedCornerShape(4.dp),
            animated = false,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.5F)
                .clipToBounds()
                .alphaMask {
                    val [startX, sign] = when (layoutDirection) {
                        LayoutDirection.Ltr -> 0F to 1F
                        LayoutDirection.Rtl -> size.width to -1F
                    }
                    // Starts at the top corner so the clipped start edge is fully transparent at every height.
                    val length = size.width * FADE_WIDTH / (1F + FADE_SLOPE * FADE_SLOPE)
                    val start = Offset(startX, 0F)
                    Brush.linearGradient(
                        0F to Color.Transparent,
                        1F to Color.Black,
                        start = start,
                        end = start + Offset(sign * length, -FADE_SLOPE * length),
                    )
                },
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp),
        ) {
            Text(
                text = YEAR_IN_REVIEW_YEAR.toString(),
                style = TraktTheme.typography.heading6,
                color = Color.White,
                maxLines = 1,
            )

            Text(
                text = stringResource(R.string.mir_banner_in_review).toUpperCase(Locale.current),
                style = TraktTheme.typography.heading6.copy(
                    fontSize = 12.sp,
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        YearInReviewCompactBanner(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
        )
    }
}

@Preview(widthDp = 400)
@Composable
private fun SeasonalPreview() {
    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        SeasonalTheme.entries.forEach { season ->
            TraktTheme(colors = season.darkColors) {
                YearInReviewCompactBanner(
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun SeasonalLightPreview() {
    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        SeasonalTheme.entries.forEach { season ->
            TraktTheme(colors = season.lightColors) {
                YearInReviewCompactBanner(
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
