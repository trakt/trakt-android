package tv.trakt.trakt.core.summary.recap.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.core.summary.lore.ui.LoreMarkdown
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.vip.VipBanner
import tv.trakt.trakt.ui.components.vip.onUpsellSeen
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun RecapChaptersView(
    chapters: ImmutableList<SeasonRecap.Chapter>,
    isVip: Boolean,
    onChapterOpen: () -> Unit,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
    modifier: Modifier = Modifier,
    initialOpenKey: String? = null,
) {
    var openKey by rememberSaveable { mutableStateOf(initialOpenKey) }

    if (!isVip || chapters.isNotEmpty()) {
        Column(
            verticalArrangement = spacedBy(12.dp),
            modifier = modifier,
        ) {
            TraktHeader(
                title = stringResource(R.string.header_recap_in_depth),
                subtitle = stringResource(R.string.text_recap_in_depth_locked).takeIf { !isVip },
            )

            if (!isVip) {
                VipBanner(
                    description = stringResource(R.string.text_recap_upsell_in_depth),
                    onClick = onVipClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onUpsellSeen(onVipSeen),
                )
            } else {
                chapters.forEach { chapter ->
                    val isOpen = openKey == chapter.key
                    RecapCard {
                        Column(verticalArrangement = spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = CenterVertically,
                                horizontalArrangement = SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onClick {
                                        openKey = if (isOpen) null else chapter.key
                                        if (!isOpen) onChapterOpen()
                                    },
                            ) {
                                Text(
                                    text = chapter.title,
                                    color = TraktTheme.colors.textPrimary,
                                    style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                                    modifier = Modifier.weight(1F),
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_chevron_down_small),
                                    tint = TraktTheme.colors.textSecondary,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(if (isOpen) 180F else 0F),
                                )
                            }

                            AnimatedVisibility(visible = isOpen) {
                                LoreMarkdown(
                                    text = chapter.body,
                                    color = TraktTheme.colors.textSecondary,
                                    style = TraktTheme.typography.paragraphSmaller.copy(lineHeight = 1.4.em),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        RecapChaptersView(
            chapters = RecapPreviewData.chapters,
            isVip = true,
            onChapterOpen = {},
            onVipClick = {},
            onVipSeen = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun ExpandedPreview() {
    TraktThemePreview {
        RecapChaptersView(
            chapters = RecapPreviewData.chapters,
            isVip = true,
            initialOpenKey = RecapPreviewData.chapters.first().key,
            onChapterOpen = {},
            onVipClick = {},
            onVipSeen = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun LockedPreview() {
    TraktThemePreview {
        RecapChaptersView(
            chapters = RecapPreviewData.chapters,
            isVip = false,
            onChapterOpen = {},
            onVipClick = {},
            onVipSeen = {},
        )
    }
}
