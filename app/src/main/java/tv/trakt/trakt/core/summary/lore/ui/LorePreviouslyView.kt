package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.common.ui.composables.LocalSpoilerState
import tv.trakt.trakt.core.summary.lore.model.LoreWatched
import tv.trakt.trakt.core.summary.lore.model.isMustWatch
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.spoilerBlur
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun LorePreviouslyView(
    lore: MediaLore,
    mediaTitle: String,
    watched: LoreWatched,
    onRevealClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spoilersHidden = LocalSpoilerState.current.enabled
    var revealed by remember { mutableStateOf(persistentSetOf<String>()) }
    val hasShows = lore.previously.any { it.title.type == MediaType.Show }

    Column(
        verticalArrangement = spacedBy(14.dp),
        modifier = modifier,
    ) {
        Column(verticalArrangement = spacedBy(2.dp)) {
            LoreSectionHeader(text = stringResource(R.string.header_movie_lore_previously))
            Text(
                text = stringResource(
                    when {
                        hasShows -> R.string.text_movie_lore_previously_caption_titles
                        else -> R.string.text_movie_lore_previously_caption
                    },
                ),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.meta,
            )
        }

        lore.previously.forEach { recap ->
            val title = recap.title
            val seen = watched.isSeen(title)
            val guarded = spoilersHidden && !seen && title.key !in revealed

            LoreRecapCard(
                recap = recap,
                seen = seen,
                mustWatch = lore.isMustWatch(title) && !seen,
                guarded = guarded,
                onRevealClick = {
                    revealed = revealed.add(title.key)
                    onRevealClick()
                },
            )
        }

        Text(
            text = stringResource(R.string.text_movie_lore_up_next_title, mediaTitle),
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.paragraphSmall,
        )
    }
}

@Composable
private fun LoreRecapCard(
    recap: MediaLore.Recap,
    seen: Boolean,
    mustWatch: Boolean,
    guarded: Boolean,
    onRevealClick: () -> Unit,
) {
    Column(
        verticalArrangement = spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TraktTheme.colors.panelCardContainer)
            .padding(14.dp),
    ) {
        LoreTitleRow(
            title = recap.title,
            seen = seen,
            trailing = {
                when {
                    guarded -> LoreRevealButton(onClick = onRevealClick)
                    mustWatch -> LoreMustWatchTag()
                }
            },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (guarded) Modifier.spoilerBlur() else Modifier),
        ) {
            LoreMarkdown(
                text = recap.summary,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmall.copy(lineHeight = 1.4.em),
            )
        }
    }
}

@Composable
private fun LoreRevealButton(onClick: () -> Unit) {
    Row(
        horizontalArrangement = spacedBy(4.dp),
        verticalAlignment = CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(100))
            .border(1.dp, TraktTheme.colors.chipContainer, RoundedCornerShape(100))
            .onClick(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_eye_off),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(R.string.button_text_movie_lore_show_spoiler),
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.meta,
        )
    }
}

@Composable
private fun LoreMustWatchTag() {
    Text(
        text = stringResource(R.string.tag_text_movie_lore_must_watch),
        color = TraktTheme.colors.tagChipContentOnAccent,
        style = TraktTheme.typography.meta,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(100))
            .background(TraktTheme.colors.accent)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        LorePreviouslyView(
            lore = PreviewLore,
            mediaTitle = "Dune: Part Two",
            watched = LoreWatched(
                movieIds = persistentSetOf(TraktId(1)),
                showIds = persistentSetOf(),
            ),
            onRevealClick = {},
        )
    }
}
