package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.core.today.model.TodayForYouItem
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.core.today.stories.watched.TodayWatchedButton
import tv.trakt.trakt.core.today.stories.watched.TodayWatchedButtonContent
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private const val POSTER_RATIO = 2F / 3F

private val PosterShape = RoundedCornerShape(12.dp)

@Composable
internal fun TodayForYouRow(
    item: TodayForYouItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
            modifier = Modifier
                .weight(1F)
                .onClick(onClick = onClick),
        ) {
            AsyncImage(
                model = item.media.images?.getPosterUrl(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(TraktTheme.size.verticalMediumMediaCardSize - 1.dp)
                    .aspectRatio(POSTER_RATIO)
                    .shadow(TraktTheme.colors.shadowDynamicSmall, PosterShape)
                    .clip(PosterShape)
                    .background(TraktTheme.colors.placeholderContainer),
            )
            Column(verticalArrangement = spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        when (item) {
                            is TodayForYouItem.UpNext -> R.string.tag_text_today_new_episode
                            is TodayForYouItem.StartWatching -> R.string.tag_text_today_released
                        },
                    ).uppercase(),
                    style = TraktTheme.typography.meta,
                    color = when (TraktTheme.colors.isLight) {
                        true -> TraktTheme.colors.accent
                        false -> TraktTheme.colors.accentPalette.shade400
                    },
                    maxLines = 1,
                )
                Text(
                    text = item.media.title,
                    style = TraktTheme.typography.cardTitle.copy(fontSize = 16.sp),
                    color = TraktTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item is TodayForYouItem.UpNext) {
                    Text(
                        text = listOf(item.episode.seasonEpisodeString(), item.episode.title).joinToString(" · "),
                        style = TraktTheme.typography.cardSubtitle,
                        color = TraktTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (LocalInspectionMode.current) {
            TodayWatchedButtonContent(isWatched = false, onClick = {})
        } else {
            TodayWatchedButton(
                item = item,
                viewModel = koinViewModel(
                    key = "today-watched-${item.key}",
                    parameters = { parametersOf(item) },
                ),
                onConfirmVisibleChange = {},
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun NewEpisodePreview() {
    TraktThemePreview {
        TodayForYouRow(
            item = TodayForYouItem.UpNext(
                show = PreviewData.show1,
                episode = PreviewData.episode1,
                releasedAt = nowUtcInstant(),
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun ReleasedMoviePreview() {
    TraktThemePreview {
        TodayForYouRow(
            item = TodayForYouItem.StartWatching(
                media = TodayMedia.MovieMedia(PreviewData.movie1),
                releasedAt = nowUtcInstant(),
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun ReleasedShowLongTitlePreview() {
    TraktThemePreview {
        TodayForYouRow(
            item = TodayForYouItem.StartWatching(
                media = TodayMedia.ShowMedia(
                    PreviewData.show1.copy(title = "A very long show title that does not fit on one line"),
                ),
                releasedAt = nowUtcInstant(),
            ),
        )
    }
}
