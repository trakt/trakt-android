package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.toMarkdownText
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.LoreTitle
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.core.summary.lore.MediaLoreState
import tv.trakt.trakt.core.summary.lore.model.LoreProgress
import tv.trakt.trakt.core.summary.lore.model.LoreTab
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.components.chips.FilterChipGroup
import tv.trakt.trakt.ui.components.vip.VipBanner
import tv.trakt.trakt.ui.components.vip.onUpsellSeen
import tv.trakt.trakt.ui.theme.TraktTheme

private val SectionSpace = 28.dp

@Composable
internal fun LoreView(
    state: MediaLoreState,
    mediaTitle: String,
    modifier: Modifier = Modifier,
    onTabClick: (LoreTab) -> Unit = {},
    onRevealClick: () -> Unit = {},
    onVipClick: () -> Unit = {},
    onVipSeen: () -> Unit = {},
) {
    val lore = state.lore ?: return
    val progress = remember(lore, state.watched) { state.progress } ?: return

    val hasProgress = lore.earlier.isNotEmpty() || lore.watchFirst?.shows.orEmpty().isNotEmpty()
    val isProgressShown = hasProgress && !(state.tab == LoreTab.Setup && lore.watchFirst != null)

    Column(
        verticalArrangement = spacedBy(20.dp),
        modifier = modifier
            .verticalScroll(
                state = rememberScrollState(),
                overscrollEffect = null,
            )
            .padding(bottom = TraktTheme.spacing.mainPageBottomSpace),
    ) {
        LoreHeader(
            lore = lore,
            mediaType = state.mediaType,
            mediaTitle = mediaTitle,
        )

        if (isProgressShown) {
            LoreProgressView(
                progress = progress,
                mediaTitle = mediaTitle,
                signedIn = state.isSignedIn,
                loading = state.isHistoryLoading,
            )
        }

        LoreTabs(
            selected = state.tab,
            vip = state.isVip,
            onTabClick = onTabClick,
        )

        when (state.tab) {
            LoreTab.Setup -> {
                LoreSetupTab(
                    lore = lore,
                    progress = progress,
                    signedIn = state.isSignedIn,
                    loading = state.isHistoryLoading,
                )
            }

            LoreTab.Lore -> {
                val locked = lore.locked
                if (locked != null) {
                    LoreLockedTab(
                        locked = locked,
                        mediaType = state.mediaType,
                        hasEarlier = lore.earlier.isNotEmpty(),
                        onVipClick = onVipClick,
                        onVipSeen = onVipSeen,
                    )
                } else {
                    LoreLoreTab(
                        lore = lore,
                        mediaType = state.mediaType,
                        mediaTitle = mediaTitle,
                        watched = state.watched ?: LoreWatched.None,
                        onRevealClick = onRevealClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoreHeader(
    lore: MediaLore,
    mediaType: MediaType,
    mediaTitle: String,
) {
    Column(verticalArrangement = spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.header_movie_lore, mediaTitle),
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.heading4,
        )

        heroLabel(lore)?.let {
            Text(
                text = it,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.meta,
            )
        }

        Text(
            text = noSpoilersLabel(mediaType),
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.meta,
        )
    }
}

@Composable
private fun LoreTabs(
    selected: LoreTab,
    vip: Boolean,
    onTabClick: (LoreTab) -> Unit,
) {
    FilterChipGroup(
        paddingVertical = PaddingValues(0.dp),
    ) {
        LoreTab.entries.forEach { tab ->
            FilterChip(
                selected = tab == selected,
                text = stringResource(
                    when (tab) {
                        LoreTab.Setup -> R.string.tab_text_movie_lore_setup
                        LoreTab.Lore -> R.string.tab_text_movie_lore_lore
                    },
                ),
                height = 32.dp,
                endAlwaysVisible = true,
                endContent = when {
                    tab == LoreTab.Lore && !vip -> {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_crown),
                                contentDescription = null,
                                tint = TraktTheme.colors.vipAccent,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(12.dp),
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
private fun LoreSetupTab(
    lore: MediaLore,
    progress: LoreProgress,
    signedIn: Boolean,
    loading: Boolean,
) {
    Column(verticalArrangement = spacedBy(SectionSpace)) {
        LoreSetup(lines = lore.setup)

        lore.watchFirst?.let {
            LoreWatchFirstView(
                watchFirst = it,
                progress = progress,
                signedIn = signedIn,
                loading = loading,
            )
        }

        lore.attribution?.let {
            LoreSource(attribution = it)
        }
    }
}

@Composable
private fun LoreSetup(lines: List<String>) {
    val lead = lines.firstOrNull() ?: return

    Column(verticalArrangement = spacedBy(10.dp)) {
        LoreMarkdown(
            text = lead,
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.paragraph.copy(fontWeight = W600, lineHeight = 1.4.em),
        )

        lines.drop(1).forEach { line ->
            LoreMarkdown(
                text = line,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmall.copy(lineHeight = 1.4.em),
            )
        }
    }
}

@Composable
private fun LoreLockedTab(
    locked: MediaLore.Locked,
    mediaType: MediaType,
    hasEarlier: Boolean,
    onVipClick: () -> Unit,
    onVipSeen: () -> Unit,
) {
    Column(verticalArrangement = spacedBy(16.dp)) {
        lockedTease(locked)?.let {
            Text(
                text = it,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmall,
            )
        }

        VipBanner(
            description = upsellLabel(type = mediaType, hasEarlier = hasEarlier),
            onClick = onVipClick,
            modifier = Modifier
                .fillMaxWidth()
                .onUpsellSeen(onVipSeen),
        )
    }
}

@Composable
private fun LoreLoreTab(
    lore: MediaLore,
    mediaType: MediaType,
    mediaTitle: String,
    watched: LoreWatched,
    onRevealClick: () -> Unit,
) {
    Column(verticalArrangement = spacedBy(SectionSpace)) {
        if (lore.lore.isEmpty() && lore.previously.isEmpty()) {
            Text(
                text = emptyLoreLabel(mediaType),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmall,
            )
        }

        if (lore.lore.isNotEmpty()) {
            LoreWorld(points = lore.lore)
        }

        if (lore.previously.isNotEmpty()) {
            LorePreviouslyView(
                lore = lore,
                mediaTitle = mediaTitle,
                watched = watched,
                onRevealClick = onRevealClick,
            )
        }

        lore.attribution?.let {
            LoreSource(attribution = it)
        }
    }
}

@Composable
private fun LoreWorld(points: List<String>) {
    Column(verticalArrangement = spacedBy(12.dp)) {
        LoreSectionHeader(text = stringResource(R.string.header_movie_lore_world))

        points.forEach { point ->
            Row(horizontalArrangement = spacedBy(10.dp)) {
                Text(
                    text = "•",
                    color = TraktTheme.colors.accent,
                    style = TraktTheme.typography.paragraphSmall,
                )
                LoreMarkdown(
                    text = point,
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.paragraphSmall.copy(lineHeight = 1.4.em),
                )
            }
        }
    }
}

@Composable
private fun LoreSource(attribution: String) {
    val uriHandler = LocalUriHandler.current

    Row(
        horizontalArrangement = spacedBy(4.dp),
        verticalAlignment = CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.text_recap_source_adapted_wikipedia),
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.meta,
            modifier = Modifier.onClick { uriHandler.openUri(attribution) },
        )
        Text(
            text = "·",
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.meta,
        )
        Text(
            text = stringResource(R.string.text_recap_source_license),
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.meta,
            modifier = Modifier.onClick { uriHandler.openUri(CC_BY_SA_URL) },
        )
    }
}

@Composable
internal fun LoreSectionHeader(text: String) {
    Text(
        text = text,
        color = TraktTheme.colors.textPrimary,
        style = TraktTheme.typography.heading5,
    )
}

@Composable
internal fun LoreMarkdown(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val linkColor = TraktTheme.colors.textPrimary
    Text(
        text = remember(text, linkColor) { text.toMarkdownText(linkColor) },
        color = color,
        style = style,
        modifier = modifier,
    )
}

private const val CC_BY_SA_URL = "https://creativecommons.org/licenses/by-sa/4.0/"

internal val PreviewLoreTitles = persistentListOf(
    LoreTitle(
        id = TraktId(1),
        slug = SlugId("dune-2021"),
        type = MediaType.Movie,
        title = "Dune",
        year = 2021,
        posterUrl = null,
    ),
    LoreTitle(
        id = TraktId(2),
        slug = SlugId("dune-prophecy"),
        type = MediaType.Show,
        title = "Dune: Prophecy",
        year = 2024,
        posterUrl = null,
    ),
)

internal val PreviewLore = MediaLore(
    kind = MediaLore.Kind.Series,
    setup = persistentListOf(
        "Paul Atreides has joined the **Fremen** after the fall of House Atreides.",
        "He wants revenge against the conspirators who destroyed his family.",
    ),
    watchFirst = MediaLore.WatchFirst(
        verdict = MediaLore.Verdict.Required,
        note = "Part Two picks up right where the first film ends.",
        movies = persistentListOf(PreviewLoreTitles[0]),
        shows = persistentListOf(),
    ),
    earlier = persistentListOf(PreviewLoreTitles[0]),
    attribution = "https://en.wikipedia.org/wiki/Dune",
    locked = null,
    lore = persistentListOf("Arrakis is the only source of the spice melange."),
    previously = persistentListOf(
        MediaLore.Recap(
            title = PreviewLoreTitles[0],
            summary = "Paul and Jessica escape into the desert and find the Fremen.",
        ),
        MediaLore.Recap(
            title = PreviewLoreTitles[1],
            summary = "The Bene Gesserit sisterhood rises to power.",
        ),
    ),
)

@PreviewTraktLightDark
@Composable
private fun SetupPreview() {
    TraktThemePreview {
        LoreView(
            state = MediaLoreState(
                enabled = true,
                lore = PreviewLore,
                user = PreviewData.user1,
                watched = LoreWatched(
                    movieIds = persistentSetOf(),
                    showIds = persistentSetOf(),
                ),
            ),
            mediaTitle = "Dune: Part Two",
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun LorePreview() {
    TraktThemePreview {
        LoreView(
            state = MediaLoreState(
                enabled = true,
                lore = PreviewLore,
                user = PreviewData.user1,
                watched = LoreWatched(
                    movieIds = persistentSetOf(TraktId(1)),
                    showIds = persistentSetOf(),
                ),
                tab = LoreTab.Lore,
            ),
            mediaTitle = "Dune: Part Two",
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun LockedPreview() {
    TraktThemePreview {
        LoreView(
            state = MediaLoreState(
                enabled = true,
                lore = PreviewLore.copy(
                    locked = MediaLore.Locked(lore = 3, previously = 1),
                    lore = persistentListOf(),
                    previously = persistentListOf(),
                ),
                tab = LoreTab.Lore,
            ),
            mediaTitle = "Dune: Part Two",
            modifier = Modifier.padding(16.dp),
        )
    }
}
