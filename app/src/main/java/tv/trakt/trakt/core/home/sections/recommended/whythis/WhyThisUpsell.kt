package tv.trakt.trakt.core.home.sections.recommended.whythis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.vip.VipChip
import tv.trakt.trakt.ui.components.vip.onUpsellSeen
import tv.trakt.trakt.ui.theme.TraktTheme

private val UpsellShape = RoundedCornerShape(16.dp)

@Composable
internal fun WhyThisUpsell(
    modifier: Modifier = Modifier,
    onVipClick: () -> Unit = {},
    onVipSeen: () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .onUpsellSeen(onVipSeen)
            .background(TraktTheme.colors.dialogOnContainer, UpsellShape)
            .onClick(onClick = onVipClick)
            .padding(start = 16.dp, end = 14.dp)
            .padding(vertical = 12.dp),
    ) {
        Column(
            verticalArrangement = spacedBy(3.dp),
            modifier = Modifier.weight(1F),
        ) {
            Text(
                text = stringResource(R.string.text_vip_upsell_recommendation_reasons_title),
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = FontWeight.W600),
            )
            Text(
                text = stringResource(R.string.text_vip_upsell_recommendation_reasons),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
            )
        }

        VipChip(
            text = stringResource(R.string.badge_text_get_vip),
            color = TraktTheme.colors.accent,
            onClick = onVipClick,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        WhyThisUpsell()
    }
}
