package tv.trakt.trakt.core.summary.recap.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.common.model.recap.ShowRecapStory
import tv.trakt.trakt.core.summary.lore.ui.LoreMarkdown
import tv.trakt.trakt.core.summary.lore.ui.LoreSetup
import tv.trakt.trakt.core.summary.lore.ui.LoreSource
import tv.trakt.trakt.core.summary.lore.ui.LoreWorldView
import tv.trakt.trakt.core.summary.recap.SeasonRecapState
import tv.trakt.trakt.core.summary.recap.model.RecapTab
import tv.trakt.trakt.core.summary.recap.model.splitRecapSummary
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.components.chips.FilterChipGroup
import tv.trakt.trakt.ui.components.chips.InfoChip
import tv.trakt.trakt.ui.components.vip.VipBanner
import tv.trakt.trakt.ui.components.vip.onUpsellSeen
import tv.trakt.trakt.ui.theme.TraktTheme

private val SectionSpace = 28.dp

@Composable
internal fun RecapView(
    state: SeasonRecapState,
    onTabClick: (RecapTab) -> Unit,
    onChapterOpen: () -> Unit,
    onPersonClick: (SlugId) -> Unit,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val recap = state.recap ?: return
    val caughtUp = state.caughtUp ?: return
    val tab = if (state.hasTabs) state.tab else RecapTab.Recap

    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = modifier,
    ) {
        FlowRow(
            horizontalArrangement = spacedBy(TraktTheme.spacing.chipsSpace),
            verticalArrangement = spacedBy(TraktTheme.spacing.chipsSpace),
        ) {
            InfoChip(
                text = recapScopeLabel(caughtUp),
                modifier = Modifier.shadow(TraktTheme.colors.shadowSmall, CircleShape),
            )
            recapProgressLabel(caughtUp)?.let {
                InfoChip(
                    text = it,
                    modifier = Modifier.shadow(TraktTheme.colors.shadowSmall, CircleShape),
                )
            }
        }

        if (state.hasTabs || !state.isVip) {
            RecapTabs(
                selected = tab,
                vip = state.isVip,
                onTabClick = onTabClick,
            )
        }

        when (tab) {
            RecapTab.Recap -> RecapTabContent(
                recap = recap,
                isVip = state.isVip,
                onChapterOpen = onChapterOpen,
                onPersonClick = onPersonClick,
                onVipClick = onVipClick,
                onVipSeen = onVipSeen,
            )
            RecapTab.Story -> RecapStoryContent(
                story = state.story,
                isVip = state.isVip,
                onPersonClick = onPersonClick,
                onVipClick = onVipClick,
                onVipSeen = onVipSeen,
            )
        }
    }
}

@Composable
private fun RecapTabs(
    selected: RecapTab,
    vip: Boolean,
    onTabClick: (RecapTab) -> Unit,
) {
    FilterChipGroup(
        paddingVertical = PaddingValues(0.dp),
    ) {
        RecapTab.entries.forEach { tab ->
            FilterChip(
                selected = tab == selected,
                text = stringResource(
                    when (tab) {
                        RecapTab.Recap -> R.string.tab_text_season_recap
                        RecapTab.Story -> R.string.tab_text_recap_story
                    },
                ),
                height = 32.dp,
                leadingAlwaysVisible = true,
                leadingContent = when {
                    tab == RecapTab.Story && !vip -> {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_crown),
                                contentDescription = null,
                                tint = when {
                                    tab == selected -> TraktTheme.colors.textPrimaryOnAccent
                                    else -> TraktTheme.colors.textPrimary
                                },
                                modifier = Modifier
                                    .size(15.dp)
                                    .graphicsLayer { translationY = -1.dp.toPx() },
                            )
                        }
                    }
                    else -> {
                        null
                    }
                },
                onClick = { onTabClick(tab) },
            )
        }
    }
}

@Composable
private fun RecapTabContent(
    recap: SeasonRecap,
    isVip: Boolean,
    onChapterOpen: () -> Unit,
    onPersonClick: (SlugId) -> Unit,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
) {
    val summary = remember(recap.summary) { splitRecapSummary(recap.summary) }

    Column(verticalArrangement = spacedBy(SectionSpace)) {
        LoreSetup(lines = summary)

        if (recap.keyPoints.isNotEmpty()) {
            LoreWorldView(
                points = recap.keyPoints,
                title = stringResource(R.string.header_recap_key_moments),
            )
        }

        RecapPeopleView(
            lines = recap.lines,
            caption = stringResource(R.string.text_recap_at_the_finale),
            onPersonClick = onPersonClick,
        )

        RecapChaptersView(
            chapters = recap.chapters,
            isVip = isVip,
            onChapterOpen = onChapterOpen,
            onVipClick = onVipClick,
            onVipSeen = onVipSeen,
        )

        recap.attribution?.let { LoreSource(attribution = it) }
    }
}

@Composable
private fun RecapStoryContent(
    story: ShowRecapStory?,
    isVip: Boolean,
    onPersonClick: (SlugId) -> Unit,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
) {
    if (!isVip || story == null) {
        VipBanner(
            description = stringResource(R.string.text_recap_upsell_story),
            onClick = onVipClick,
            modifier = Modifier
                .fillMaxWidth()
                .onUpsellSeen(onVipSeen),
        )
        return
    }

    Column(verticalArrangement = spacedBy(SectionSpace)) {
        Text(
            text = stringResource(R.string.text_recap_story_description),
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.paragraphSmall,
        )

        StorySegments(segments = story.segments)

        RecapPeopleView(
            lines = story.lines,
            caption = stringResource(R.string.text_recap_at_the_finale),
            onPersonClick = onPersonClick,
        )
    }
}

@Composable
private fun StorySegments(segments: ImmutableList<ShowRecapStory.Segment>) {
    Column(verticalArrangement = spacedBy(12.dp)) {
        segments.forEach { segment ->
            RecapCard {
                Column(verticalArrangement = spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.text_season_number, segment.season),
                        color = TraktTheme.colors.textPrimary,
                        style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                    )
                    LoreMarkdown(
                        text = segment.text,
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.paragraphSmaller.copy(lineHeight = 1.4.em),
                    )
                }
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        RecapView(
            state = SeasonRecapState(
                enabled = true,
                user = PreviewData.user1.copy(isVip = true),
                caughtUp = RecapPreviewData.caughtUp,
                recap = RecapPreviewData.recap,
                story = RecapPreviewData.story,
            ),
            onTabClick = {},
            onChapterOpen = {},
            onPersonClick = {},
            onVipClick = {},
            onVipSeen = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun LockedPreview() {
    TraktThemePreview {
        RecapView(
            state = SeasonRecapState(
                enabled = true,
                user = PreviewData.user1,
                caughtUp = RecapPreviewData.caughtUp,
                recap = RecapPreviewData.recap,
            ),
            onTabClick = {},
            onChapterOpen = {},
            onPersonClick = {},
            onVipClick = {},
            onVipSeen = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun StoryPreview() {
    TraktThemePreview {
        RecapView(
            state = SeasonRecapState(
                enabled = true,
                user = PreviewData.user1.copy(isVip = true),
                caughtUp = RecapPreviewData.caughtUp,
                recap = RecapPreviewData.recap,
                story = RecapPreviewData.story,
                tab = RecapTab.Story,
            ),
            onTabClick = {},
            onChapterOpen = {},
            onPersonClick = {},
            onVipClick = {},
            onVipSeen = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
