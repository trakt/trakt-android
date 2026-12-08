package tv.trakt.trakt.core.main.ui.offline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.ui.theme.colors.Red500
import tv.trakt.trakt.common.ui.theme.colors.White
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

internal val OfflineBannerHeight = 26.dp

@Composable
internal fun ColumnScope.MainOfflineView(state: OfflineState) {
    AnimatedVisibility(
        visible = state.offline,
        enter = fadeIn(tween(250)) + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut(tween(150)),
        modifier = Modifier.align(CenterHorizontally),
    ) {
        OfflineBanner()
    }
}

@Composable
private fun OfflineBanner() {
    Row(
        horizontalArrangement = spacedBy(8.dp),
        verticalAlignment = CenterVertically,
        modifier = Modifier
            .height(OfflineBannerHeight)
            .clip(RoundedCornerShape(100))
            .background(Red500)
            .padding(horizontal = 14.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_wifi_off),
            contentDescription = null,
            tint = White,
            modifier = Modifier.size(16.dp),
        )

        Text(
            text = stringResource(R.string.text_no_internet_connection),
            color = White,
            style = TraktTheme.typography.paragraphSmaller.copy(
                fontSize = 12.sp,
            ),
            maxLines = 1,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Column(
            modifier = Modifier.padding(TraktTheme.spacing.mainPageHorizontalSpace),
        ) {
            OfflineBanner()
        }
    }
}
