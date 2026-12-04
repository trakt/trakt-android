package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.core.user.UserCollectionState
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
import tv.trakt.trakt.ui.components.chips.InfoChip
import tv.trakt.trakt.ui.components.vip.VipBanner
import tv.trakt.trakt.ui.components.vip.onUpsellSeen
import tv.trakt.trakt.ui.theme.TraktTheme

private val SectionSpace = 28.dp

@Composable
internal fun LoreView(
    state: MediaLoreState,
    mediaTitle: String,
    modifier: Modifier = Modifier,
    mediaPoster: String? = null,
    onTabClick: (LoreTab) -> Unit = {},
    onRevealClick: () -> Unit = {},
    onVipClick: () -> Unit = {},
    onVipSeen: () -> Unit = {},
    onTitleClick: (LoreTitle) -> Unit = {},
    onTitleMoreClick: (LoreTitle) -> Unit = {},
) {
    val lore = state.lore ?: return
    val progress = remember(lore, state.watched) { state.progress } ?: return

    val hasProgress = lore.earlier.isNotEmpty() || lore.watchFirst?.shows.orEmpty().isNotEmpty()
    val isProgressShown = hasProgress && !(state.tab == LoreTab.Setup && lore.watchFirst != null)

    Column(
        verticalArrangement = spacedBy(20.dp),
        modifier = modifier,
    ) {
        Column(verticalArrangement = spacedBy(16.dp)) {
            LoreHeader(
                lore = lore,
                mediaType = state.mediaType,
            )

            LoreTabs(
                selected = state.tab,
                vip = state.isVip,
                onTabClick = onTabClick,
            )
        }

        if (isProgressShown) {
            LoreProgressView(
                progress = progress,
                mediaTitle = mediaTitle,
                signedIn = state.isSignedIn,
                loading = state.isHistoryLoading,
            )
        }

        when (state.tab) {
            LoreTab.Setup -> {
                LoreSetupTab(
                    lore = lore,
                    progress = progress,
                    signedIn = state.isSignedIn,
                    loading = state.isHistoryLoading,
                    collection = state.collection,
                    onTitleClick = onTitleClick,
                    onTitleMoreClick = onTitleMoreClick.takeIf { state.isSignedIn },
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
                        mediaPoster = mediaPoster,
                        lore = lore,
                        mediaType = state.mediaType,
                        mediaTitle = mediaTitle,
                        watched = state.watched ?: LoreWatched.None,
                        collection = state.collection,
                        onRevealClick = onRevealClick,
                        onTitleClick = onTitleClick,
                        onTitleMoreClick = onTitleMoreClick.takeIf { state.isSignedIn },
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
) {
    FlowRow(
        horizontalArrangement = spacedBy(TraktTheme.spacing.chipsSpace),
        verticalArrangement = spacedBy(TraktTheme.spacing.chipsSpace),
    ) {
        heroLabel(lore)?.let {
            InfoChip(
                text = it,
                modifier = Modifier.shadow(
                    elevation = TraktTheme.colors.shadowSmall,
                    shape = CircleShape,
                ),
            )
        }

        InfoChip(
            text = noSpoilersLabel(mediaType),
            modifier = Modifier.shadow(
                elevation = TraktTheme.colors.shadowSmall,
                shape = CircleShape,
            ),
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
                leadingAlwaysVisible = true,
                leadingContent = when {
                    tab == LoreTab.Lore && !vip -> {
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
                                    .graphicsLayer {
                                        translationY = -1.dp.toPx()
                                    },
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
    collection: UserCollectionState,
    onTitleClick: (LoreTitle) -> Unit,
    onTitleMoreClick: ((LoreTitle) -> Unit)?,
) {
    Column(verticalArrangement = spacedBy(SectionSpace)) {
        LoreSetup(lines = lore.setup)

        lore.watchFirst?.let {
            LoreWatchFirstView(
                watchFirst = it,
                progress = progress,
                signedIn = signedIn,
                loading = loading,
                collection = collection,
                onTitleClick = onTitleClick,
                onTitleMoreClick = onTitleMoreClick,
            )
        }

        lore.attribution?.let {
            LoreSource(attribution = it)
        }
    }
}

@Composable
internal fun LoreSetup(lines: List<String>) {
    val lead = lines.firstOrNull() ?: return

    Column(verticalArrangement = spacedBy(12.dp)) {
        LoreMarkdown(
            text = lead,
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.paragraph.copy(fontWeight = W600, lineHeight = 1.2.em),
        )

        lines.drop(1).forEach { line ->
            LoreMarkdown(
                text = line,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller.copy(lineHeight = 1.3.em),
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
    mediaPoster: String?,
    lore: MediaLore,
    mediaType: MediaType,
    mediaTitle: String,
    watched: LoreWatched,
    collection: UserCollectionState,
    onRevealClick: () -> Unit,
    onTitleClick: (LoreTitle) -> Unit,
    onTitleMoreClick: ((LoreTitle) -> Unit)?,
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
            LoreWorldView(points = lore.lore)
        }

        if (lore.previously.isNotEmpty()) {
            LorePreviouslyView(
                lore = lore,
                mediaTitle = mediaTitle,
                mediaPoster = mediaPoster,
                watched = watched,
                collection = collection,
                onRevealClick = onRevealClick,
                onTitleClick = onTitleClick,
                onTitleMoreClick = onTitleMoreClick,
            )
        }

        lore.attribution?.let {
            LoreSource(attribution = it)
        }
    }
}

@Composable
internal fun LoreSource(attribution: String) {
    val uriHandler = LocalUriHandler.current

    Row(
        horizontalArrangement = spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val style = TraktTheme.typography.paragraphSmaller
            .copy(fontSize = 10.sp)
        Text(
            text = stringResource(R.string.text_recap_source_adapted_wikipedia),
            color = TraktTheme.colors.textSecondary,
            style = style,
            modifier = Modifier.onClick { uriHandler.openUri(attribution) },
        )
        Text(
            text = "•",
            color = TraktTheme.colors.textSecondary,
            style = style,
        )
        Text(
            text = stringResource(R.string.text_recap_source_license),
            color = TraktTheme.colors.textSecondary,
            style = style,
            modifier = Modifier.onClick { uriHandler.openUri(CC_BY_SA_URL) },
        )
    }
}

@Composable
internal fun LoreMarkdown(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    val linkColor = TraktTheme.colors.textPrimary
    Text(
        text = remember(text, linkColor) { text.toMarkdownText(linkColor) },
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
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
    lore = persistentListOf(
        "Arrakis is the only source of the spice melange.",
        "Whoever controls the spice controls the empire.",
        "The Fremen have survived the desert for generations.",
    ),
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
