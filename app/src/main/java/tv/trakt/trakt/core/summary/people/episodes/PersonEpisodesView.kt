package tv.trakt.trakt.core.summary.people.episodes

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.coil.withFallback
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Images.Size.Thumb
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.ui.theme.colors.Red400
import tv.trakt.trakt.core.summary.people.model.PersonEpisodeCredit
import tv.trakt.trakt.core.summary.people.model.crewJobStringRes
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.helpers.extensions.isSpoilerHidden
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.mediacards.PanelHorizontalMediaCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.PanelHorizontalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

private const val MAX_SKELETON_COUNT = 10

@Composable
internal fun PersonEpisodesView(
    target: PersonEpisodesTarget,
    viewModel: PersonEpisodesViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    PersonEpisodesContent(
        show = target.show,
        episodesCount = target.episodesCount,
        state = state,
        modifier = modifier,
    )
}

@Composable
private fun PersonEpisodesContent(
    show: Show,
    state: PersonEpisodesState,
    modifier: Modifier = Modifier,
    episodesCount: Int? = null,
) {
    val episodes = state.episodes

    LazyColumn(
        verticalArrangement = spacedBy(TraktTheme.spacing.contextItemsSpace),
        contentPadding = PaddingValues(
            bottom = 12.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        ),
        overscrollEffect = null,
        modifier = modifier,
    ) {
        item(key = "header") {
            TraktHeader(
                title = show.title,
                subtitle = episodes?.let {
                    stringResource(R.string.tag_text_number_of_episodes, it.size)
                } ?: "ㅤ",
            )
        }

        if (state.error != null) {
            item(key = "error") {
                Text(
                    text = stringResource(R.string.error_text_unexpected_error_short),
                    style = TraktTheme.typography.paragraphSmaller,
                    color = Red400,
                )
            }
        } else if (episodes == null || (state.loading.isLoading && episodes.isEmpty())) {
            items(count = episodesCount?.coerceIn(1, MAX_SKELETON_COUNT) ?: MAX_SKELETON_COUNT) {
                PanelHorizontalMediaSkeletonCard(
                    containerColor = TraktTheme.colors.skeletonPanelContainer,
                    shimmerColor = TraktTheme.colors.skeletonPanelShimmer,
                )
            }
        } else {
            items(
                items = episodes,
                key = { it.episode.ids.trakt.value },
            ) { credit ->
                PersonEpisodeItem(
                    credit = credit,
                    show = show,
                    watched = state.collection.isEpisodeWatched(credit.episode.ids.trakt),
                )
            }
        }
    }
}

@Composable
private fun PersonEpisodeItem(
    credit: PersonEpisodeCredit,
    show: Show,
    watched: Boolean,
    modifier: Modifier = Modifier,
) {
    val episode = credit.episode
    val isReleased = episode.rememberReleased()
    val isSpoilerHidden = episode.isSpoilerHidden()
    val fanartUrl = show.images?.getFanartUrl(Thumb)

    PanelHorizontalMediaCard(
        modifier = modifier,
        title = episode.title,
        titleSpoilerHidden = isSpoilerHidden,
        subtitle = stringResource(
            R.string.episode_footer_season_episode,
            episode.season,
            episode.number,
        ),
        more = false,
        watched = watched,
        containerColor = TraktTheme.colors.dialogOnContainer,
        contentImageUrl = when {
            !isReleased || isSpoilerHidden -> fanartUrl
            else -> episode.images?.getScreenshotUrl(Thumb).withFallback(fanartUrl)
        },
        containerImageUrl = null,
        footerContent = {
            PersonEpisodeFooter(
                role = rememberRole(credit),
            )
        },
    )
}

@Composable
private fun PersonEpisodeFooter(
    role: String,
    modifier: Modifier = Modifier,
) {
    val textStyle = TraktTheme.typography.cardSubtitle.copy(
        fontSize = 11.sp,
        fontWeight = W500,
    )

    Row(
        horizontalArrangement = spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = role,
            style = textStyle,
            color = TraktTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1F),
        )
    }
}

@Composable
private fun rememberRole(credit: PersonEpisodeCredit): String {
    val characters = credit.characters.joinToString(", ")
    val jobs = credit.jobs.map { job ->
        crewJobStringRes(job)?.let { stringResource(it) } ?: job
    }

    return when {
        characters.isNotEmpty() -> stringResource(R.string.text_credited_as_character, characters)
        else -> jobs.joinToString(", ")
    }
}

@PreviewTraktLightDark
@Composable
private fun PersonEpisodesContentPreview() {
    TraktThemePreview {
        PersonEpisodesContent(
            show = PreviewData.show1,
            state = PersonEpisodesState(
                episodes = persistentListOf(
                    PersonEpisodeCredit(
                        episode = PreviewData.episode1,
                        characters = persistentListOf("Self"),
                        jobs = persistentListOf(),
                    ),
                    PersonEpisodeCredit(
                        episode = PreviewData.newEpisode,
                        characters = persistentListOf(),
                        jobs = persistentListOf("Director"),
                    ),
                ),
                collection = UserCollectionState(
                    watchedEpisodes = persistentSetOf(PreviewData.episode1.ids.trakt),
                ),
                loading = LoadingState.Done,
            ),
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PersonEpisodesErrorPreview() {
    TraktThemePreview {
        PersonEpisodesContent(
            show = PreviewData.show1,
            state = PersonEpisodesState(
                loading = LoadingState.Done,
                error = Exception(),
            ),
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PersonEpisodesLoadingPreview() {
    TraktThemePreview {
        PersonEpisodesContent(
            show = PreviewData.show1,
            episodesCount = 3,
            state = PersonEpisodesState(
                loading = LoadingState.Loading,
            ),
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}
