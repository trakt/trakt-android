package tv.trakt.trakt.ui.components.yir

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.vip.VipChip
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private const val FADE_WIDTH = 0.5F
private const val FADE_SLOPE = 0.33F

private val BannerHeight = 120.dp
private val CloseScrim = Color.Black.copy(alpha = 0.75F)
private val TaglineColor = Color.White.copy(alpha = 0.7F)

@Composable
internal fun YearInReviewCompactBanner(
    year: Int,
    upsell: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onCloseClick: () -> Unit = {},
) {
    Box(
        modifier = modifier
            .height(BannerHeight)
            .shadow(TraktTheme.colors.shadowLarge, DefaultCardShape)
            .clip(DefaultCardShape)
            .yearInReviewBackground()
            .onClick(onClick = onClick),
    ) {
        YearInReviewPosterRibbons(
            posterWidth = { maxHeight * 0.6F * POSTER_RATIO },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.5F)
                .clipToBounds()
                .alphaMask {
                    val (startX, sign) = when (layoutDirection) {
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
            verticalArrangement = spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.6F)
                .padding(start = 20.dp),
        ) {
            Text(
                text = when {
                    upsell -> stringResource(R.string.header_year_in_review_upsell_banner, year)
                    else -> stringResource(R.string.header_year_in_review_banner, year)
                },
                style = TraktTheme.typography.heading5,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = when {
                    upsell -> stringResource(R.string.text_year_in_review_upsell_banner_tagline)
                    else -> stringResource(R.string.text_year_in_review_banner_tagline)
                },
                style = TraktTheme.typography.paragraphSmaller.copy(
                    fontSize = 12.sp,
                ),
                color = TaglineColor,
                maxLines = if (upsell) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (upsell) {
                VipChip(
                    text = stringResource(R.string.button_text_year_in_review_upsell, year),
                    onClick = onClick,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .wrapContentWidth(align = Alignment.Start, unbounded = true),
                )
            }
        }

        Icon(
            painter = painterResource(R.drawable.ic_close),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .onClick(onClick = onCloseClick)
                .background(CloseScrim, CircleShape)
                .padding(5.dp)
                .size(12.dp),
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
            YearInReviewCompactBanner(
                year = 2026,
                upsell = false,
                modifier = Modifier.fillMaxWidth(),
            )
            YearInReviewCompactBanner(
                year = 2026,
                upsell = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
