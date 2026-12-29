@file:Suppress("FunctionName")

package tv.trakt.trakt.core.summary.shows.features.seasons.all.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.extensions.rememberDurationFormat
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.summary.shows.features.seasons.model.EpisodeItem
import tv.trakt.trakt.core.summary.shows.features.seasons.ui.EpisodeListItem
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.skeletons.PanelHorizontalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

internal fun LazyListScope.SeasonEpisodesSection(
    show: Show?,
    season: Int,
    episodes: ImmutableList<EpisodeItem>,
    loading: Boolean,
    spoilersHidden: Boolean,
    contentPadding: PaddingValues,
    onEpisodeClick: ((EpisodeItem) -> Unit)?,
    onCheckEpisodeClick: ((EpisodeItem) -> Unit)?,
    onCheckEpisodeLongClick: ((EpisodeItem) -> Unit)?,
    onMoreClick: ((EpisodeItem) -> Unit)?,
    selectedEpisodeId: TraktId? = null,
    progressInPanel: Boolean = false,
    ratings: ImmutableMap<TraktId, UserRating> = persistentMapOf(),
    onRateClick: ((EpisodeItem, Int?) -> Unit)? = null,
) {
    when {
        loading -> {
            item(
                key = "season_progress_summary_load",
            ) {
                SeasonProgressSummarySkeleton(
                    inPanel = progressInPanel,
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = if (progressInPanel) 23.dp else 23.dp),
                )
            }
            items(count = 10) {
                PanelHorizontalMediaSkeletonCard(
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = 12.dp),
                )
            }
        }
        else -> {
            item(
                key = "season_progress_summary",
            ) {
                val airedEpisodes = remember(episodes) {
                    episodes.filter { it.isWatched || it.episode.isReleased }
                }

                val watchedEpisodes = remember(airedEpisodes) {
                    airedEpisodes.count { it.isWatched }
                }

                val leftEpisodes = remember(airedEpisodes) {
                    airedEpisodes.count { !it.isWatched }
                }

                val leftRuntime = remember(airedEpisodes) {
                    airedEpisodes
                        .filter { !it.isWatched }
                        .sumOf { it.episode.runtime?.inWholeMinutes ?: 0 }
                }

                val progressPercent = remember(airedEpisodes) {
                    if (airedEpisodes.isEmpty()) {
                        0F
                    } else {
                        watchedEpisodes.toFloat() / airedEpisodes.size.toFloat()
                    }
                }

                SeasonProgressSummary(
                    season = season,
                    startText = stringResource(R.string.text_stats_episodes_count, watchedEpisodes),
                    endText = when {
                        leftEpisodes == 0 -> {
                            ""
                        }
                        else -> {
                            "${
                                stringResource(
                                    R.string.tag_text_remaining_episodes,
                                    leftEpisodes,
                                )
                            }  •  ${rememberDurationFormat(leftRuntime)}"
                        }
                    },
                    progressPercent = progressPercent,
                    inPanel = progressInPanel,
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = if (progressInPanel) 20.dp else 23.dp),
                )
            }

            items(
                items = episodes,
                key = { it.episode.ids.trakt.value },
            ) { item ->
                EpisodeListItem(
                    show = requireNotNull(show),
                    episode = item,
                    spoilersHidden = spoilersHidden,
                    onClick = onEpisodeClick,
                    onCheckClick = onCheckEpisodeClick,
                    onCheckLongClick = onCheckEpisodeLongClick,
                    onMoreClick = onMoreClick,
                    rating = ratings[item.episode.ids.trakt],
                    onRateClick = onRateClick,
                    highlighted = item.episode.ids.trakt == selectedEpisodeId,
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = 12.dp)
                        .animateItem(fadeInSpec = null, fadeOutSpec = null),
                )
            }
        }
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun PreviewSeasonEpisodesSection() {
    TraktTheme {
        val episodes = (1..6).map { n ->
            EpisodeItem(
                episode = PreviewData.episode1.copy(
                    ids = PreviewData.episode1.ids.copy(trakt = n.toTraktId()),
                    number = n,
                    title = "Episode $n",
                ),
                isWatched = n < 4,
                isCheckable = true,
            )
        }.toImmutableList()

        val contentPadding = PaddingValues(
            horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
        )
        LazyColumn(
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxSize()
                .background(TraktTheme.colors.backgroundPrimary),
        ) {
            SeasonEpisodesSection(
                show = PreviewData.show1,
                season = 1,
                episodes = episodes,
                loading = false,
                spoilersHidden = false,
                contentPadding = contentPadding,
                onEpisodeClick = null,
                onCheckEpisodeClick = null,
                onCheckEpisodeLongClick = null,
                onMoreClick = null,
                selectedEpisodeId = 2.toTraktId(),
                ratings = persistentMapOf(
                    1.toTraktId() to UserRating(
                        mediaId = 1.toTraktId(),
                        mediaType = MediaType.Episode,
                        rating = 8,
                    ),
                ),
                onRateClick = { _, _ -> },
            )
        }
    }
}
