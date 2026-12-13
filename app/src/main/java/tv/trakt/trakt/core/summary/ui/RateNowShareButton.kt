package tv.trakt.trakt.core.summary.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.core.ratings.ui.RatingSeparator
import tv.trakt.trakt.core.ratings.ui.ratingbar.RatingBarTopPadding
import tv.trakt.trakt.core.share.panel.ShareIconButton
import tv.trakt.trakt.helpers.extensions.TraktThemePreview

internal const val RATE_NOW_SOURCE = "rate-now"
internal const val MEDIA_SHARE_SOURCE = "media"
internal const val EPISODE_SHARE_SOURCE = "episode"

@Composable
internal fun RateNowShareButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier.padding(top = RatingBarTopPadding),
    ) {
        RatingSeparator()
        ShareIconButton(
            size = 22.dp,
            onClick = onClick,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        RateNowShareButton(onClick = {})
    }
}
