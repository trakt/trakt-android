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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private val BannerHeight = 116.dp
private val CloseScrim = Color.Black.copy(alpha = 0.4F)
private val TaglineColor = Color.White.copy(alpha = 0.7F)

@Composable
internal fun YearInReviewCompactBanner(
    year: Int,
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
                .fillMaxWidth(0.55F)
                .clipToBounds()
                .alphaMask {
                    val (startX, endX) = when (layoutDirection) {
                        LayoutDirection.Ltr -> 0F to size.width
                        LayoutDirection.Rtl -> size.width to 0F
                    }
                    Brush.horizontalGradient(
                        0F to Color.Transparent,
                        0.4F to Color.Black,
                        startX = startX,
                        endX = endX,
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
                text = stringResource(R.string.header_year_in_review_banner, year),
                style = TraktTheme.typography.heading5,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = stringResource(R.string.text_year_in_review_banner_tagline),
                style = TraktTheme.typography.paragraphSmaller,
                color = TaglineColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
        YearInReviewCompactBanner(
            year = 2026,
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
        )
    }
}
