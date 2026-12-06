package tv.trakt.trakt.core.settings.features.genres

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.TraktTheme

private const val GENRE_LIMIT = 5
private const val GRID_COLUMNS = 4
private const val DISABLED_ALPHA = 0.33F

private val genreIcons = mapOf(
    MediaGenre.Action to R.drawable.ic_genre_action,
    MediaGenre.Adventure to R.drawable.ic_genre_adventure,
    MediaGenre.Animation to R.drawable.ic_genre_animation,
    MediaGenre.Anime to R.drawable.ic_genre_anime,
    MediaGenre.Biography to R.drawable.ic_genre_biography,
    MediaGenre.Children to R.drawable.ic_genre_children,
    MediaGenre.Comedy to R.drawable.ic_genre_comedy,
    MediaGenre.Crime to R.drawable.ic_genre_crime,
    MediaGenre.Documentary to R.drawable.ic_genre_documentary,
    MediaGenre.Drama to R.drawable.ic_genre_drama,
    MediaGenre.Family to R.drawable.ic_genre_family,
    MediaGenre.Fantasy to R.drawable.ic_genre_fantasy,
    MediaGenre.History to R.drawable.ic_genre_history,
    MediaGenre.Holiday to R.drawable.ic_genre_holiday,
    MediaGenre.Horror to R.drawable.ic_genre_horror,
    MediaGenre.Musical to R.drawable.ic_genre_musical,
    MediaGenre.Mystery to R.drawable.ic_genre_mystery,
    MediaGenre.Romance to R.drawable.ic_genre_romance,
    MediaGenre.ScienceFiction to R.drawable.ic_genre_science_fiction,
    MediaGenre.Superhero to R.drawable.ic_genre_superhero,
    MediaGenre.Suspense to R.drawable.ic_genre_suspense,
    MediaGenre.Thriller to R.drawable.ic_genre_thriller,
    MediaGenre.War to R.drawable.ic_genre_war,
    MediaGenre.Western to R.drawable.ic_genre_western,
)

private data class GenreOption(
    val genre: MediaGenre,
    val icon: Int,
    val name: String,
)

@Composable
internal fun GenresView(
    title: String,
    subtitle: String,
    current: ImmutableList<MediaGenre>,
    modifier: Modifier = Modifier,
    onApply: (List<MediaGenre>) -> Unit = { },
) {
    val initial = remember(current) { current.filter { it in genreIcons } }
    var selected by remember { mutableStateOf(initial) }

    val catalog = genreIcons.entries
        .map { (genre, icon) -> GenreOption(genre, icon, stringResource(genre.displayStringRes)) }
        .sortedBy { it.name }

    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier
            .verticalScroll(
                state = rememberScrollState(),
                overscrollEffect = null,
            )
            .padding(bottom = 24.dp),
    ) {
        TraktHeader(
            title = title,
            subtitle = subtitle,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
        )

        Column(
            verticalArrangement = spacedBy(8.dp),
            modifier = Modifier
                .padding(horizontal = 24.dp),
        ) {
            for (row in catalog.chunked(GRID_COLUMNS)) {
                Row(horizontalArrangement = spacedBy(8.dp)) {
                    for (option in row) {
                        val isSelected = option.genre in selected
                        val enabled = isSelected || selected.size < GENRE_LIMIT
                        GenreCard(
                            option = option,
                            selected = isSelected,
                            enabled = enabled,
                            onClick = {
                                selected = when {
                                    isSelected -> selected - option.genre
                                    enabled -> selected + option.genre
                                    else -> selected
                                }
                            },
                            modifier = Modifier.weight(1F),
                        )
                    }
                    repeat(GRID_COLUMNS - row.size) {
                        Spacer(Modifier.weight(1F))
                    }
                }
            }
        }

        PrimaryButton(
            text = stringResource(R.string.button_text_apply),
            enabled = selected.toSet() != initial.toSet(),
            onClick = { onApply(selected) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp),
        )
    }
}

@Composable
private fun GenreCard(
    option: GenreOption,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val foreground = when {
        selected -> TraktTheme.colors.textPrimary
        else -> TraktTheme.colors.textSecondary
    }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1F else DISABLED_ALPHA),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy(6.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1F)
                .background(TraktTheme.colors.dialogOnContainer, shape)
                .border(
                    width = 2.dp,
                    color = if (selected) TraktTheme.colors.accent else Color.Transparent,
                    shape = shape,
                )
                .onClick(
                    enabled = enabled,
                    throttle = false,
                    onClick = onClick,
                )
                .padding(6.dp),
        ) {
            Icon(
                painter = painterResource(option.icon),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = option.name,
                style = TraktTheme.typography.meta,
                color = foreground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        GenresView(
            title = "Genres you Like",
            subtitle = "Select up to 5 genres which you'd like to see more of.",
            current = persistentListOf(
                MediaGenre.Action,
                MediaGenre.Comedy,
                MediaGenre.Drama,
                MediaGenre.Horror,
                MediaGenre.ScienceFiction,
            ),
        )
    }
}
