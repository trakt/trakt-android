package tv.trakt.trakt.ui.components.yir

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import tv.trakt.trakt.common.Config.YEAR_IN_REVIEW_YEAR
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun YearInReviewBanner(
    modifier: Modifier = Modifier,
    onCheckClick: () -> Unit = {},
    onCloseClick: () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .yearInReviewBackground(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = 24.dp,
                    start = 12.dp,
                    end = 12.dp,
                ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_trakt_logo),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.height(32.dp),
            )

            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .align(Alignment.CenterEnd)
                    .size(20.dp)
                    .onClick(onClick = onCloseClick),
            )
        }

        YearInReviewPosterRibbons(
            posterWidth = { min(maxWidth * 0.32F, 180.dp) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1F)
                .clipToBounds()
                .alphaMask {
                    Brush.verticalGradient(
                        0.8F to Color.Black,
                        1F to Color.Transparent,
                    )
                },
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy(48.dp),
            modifier = Modifier.padding(
                start = 24.dp,
                end = 24.dp,
                top = 16.dp,
                bottom = 32.dp,
            ),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.header_year_in_review_banner, YEAR_IN_REVIEW_YEAR),
                    style = TraktTheme.typography.heading2,
                    color = TraktTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.text_year_in_review_banner_tagline),
                    style = TraktTheme.typography.paragraphSmall,
                    color = TraktTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            PrimaryButton(
                text = stringResource(R.string.button_text_continue),
                onClick = onCheckClick,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(device = "id:pixel_5")
@Composable
private fun Preview() {
    TraktTheme {
        YearInReviewBanner()
    }
}
