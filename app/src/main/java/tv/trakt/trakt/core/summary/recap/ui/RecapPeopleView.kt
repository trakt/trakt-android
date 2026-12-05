package tv.trakt.trakt.core.summary.recap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.recap.RecapLine
import tv.trakt.trakt.core.summary.lore.ui.LoreMarkdown
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private val HeadshotSize = 48.dp
private val CardPadding = 14.dp

@Composable
internal fun RecapPeopleView(
    lines: ImmutableList<RecapLine>,
    caption: String,
    onPersonClick: (SlugId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (personLines, openLines) = lines.partition { it.people.isNotEmpty() }

    if (lines.isNotEmpty()) {
        Column(
            verticalArrangement = spacedBy(12.dp),
            modifier = modifier,
        ) {
            if (personLines.isNotEmpty()) {
                TraktHeader(
                    title = stringResource(R.string.header_recap_where_things_stand),
                    subtitle = caption,
                )
                personLines.forEach { line ->
                    RecapPersonCard(line = line, onPersonClick = onPersonClick)
                }
            }

            if (openLines.isNotEmpty()) {
                TraktHeader(
                    title = stringResource(R.string.header_recap_open_thread),
                    modifier = Modifier.padding(top = 16.dp),
                )
                openLines.forEach { line ->
                    RecapCard {
                        LoreMarkdown(
                            text = line.text,
                            color = TraktTheme.colors.textSecondary,
                            style = TraktTheme.typography.paragraphSmaller.copy(lineHeight = 1.4.em),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapPersonCard(
    line: RecapLine,
    onPersonClick: (SlugId) -> Unit,
) {
    RecapCard {
        Column(verticalArrangement = spacedBy(12.dp)) {
            line.people.forEach { person ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = spacedBy(10.dp),
                    modifier = Modifier.onClick { onPersonClick(person.slug) },
                ) {
                    AsyncImage(
                        model = person.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        error = painterResource(R.drawable.ic_person_placeholder),
                        fallback = painterResource(R.drawable.ic_person_placeholder),
                        modifier = Modifier
                            .size(HeadshotSize)
                            .shadow(TraktTheme.colors.shadowSmall, CircleShape)
                            .clip(CircleShape)
                            .background(TraktTheme.colors.dialogOnContainer),
                    )
                    Column {
                        Text(
                            text = person.character ?: person.name,
                            color = TraktTheme.colors.textPrimary,
                            style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
                        )
                        if (person.character != null) {
                            Text(
                                text = person.name,
                                color = TraktTheme.colors.textSecondary,
                                style = TraktTheme.typography.paragraphSmaller,
                            )
                        }
                    }
                }
            }

            LoreMarkdown(
                text = line.text,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller.copy(lineHeight = 1.4.em),
            )
        }
    }
}

@Composable
internal fun RecapCard(
    modifier: Modifier = Modifier,
    containerColor: Color = TraktTheme.colors.panelCardContainer,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, DefaultCardShape)
            .background(containerColor, DefaultCardShape)
            .padding(CardPadding),
    ) {
        content()
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        RecapPeopleView(
            lines = RecapPreviewData.lines,
            caption = "At the finale",
            onPersonClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
