package tv.trakt.trakt.core.summary.people.episodes

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.coil.withFallback
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Images.Size.Thumb
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.core.episodes.ui.EpisodeMetaFooter
import tv.trakt.trakt.core.summary.people.model.PersonEpisodeCredit
import tv.trakt.trakt.core.summary.people.model.crewJobStringRes
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.helpers.extensions.isSpoilerHidden
import tv.trakt.trakt.helpers.extensions.spoilerFreeTitle
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.mediacards.PanelMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun PersonEpisodesView(
    show: Show,
    viewModel: PersonEpisodesViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    PersonEpisodesContent(
        show = show,
        state = state,
        modifier = modifier,
    )
}

@Composable
private fun PersonEpisodesContent(
    show: Show,
    state: PersonEpisodesState,
    modifier: Modifier = Modifier,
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
                } ?: stringResource(R.string.text_credited_episodes),
            )
        }

        if (state.error != null) {
            item(key = "error") {
                Text(
                    text = stringResource(R.string.error_text_unexpected_error_short),
                    style = TraktTheme.typography.paragraphSmaller,
                    color = TraktTheme.colors.textSecondary,
                )
            }
        } else if (episodes == null || (state.loading.isLoading && episodes.isEmpty())) {
            item(key = "loading") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                ) {
                    FilmProgressIndicator(size = 32.dp)
                }
            }
        } else {
            items(
                items = episodes,
                key = { it.episode.ids.trakt.value },
            ) { credit ->
                PersonEpisodeItem(
                    credit = credit,
                    show = show,
                )
            }
        }
    }
}

@Composable
private fun PersonEpisodeItem(
    credit: PersonEpisodeCredit,
    show: Show,
    modifier: Modifier = Modifier,
) {
    val episode = credit.episode
    val role = rememberRole(credit)

    PanelMediaCard(
        modifier = modifier,
        title = episode.spoilerFreeTitle(),
        titleOriginal = null,
        subtitle = role,
        subtitleMaxLines = 2,
        more = false,
        watched = false,
        watchlist = false,
        containerColor = TraktTheme.colors.dialogOnContainer,
        contentImageUrl = show.images?.getPosterUrl(),
        containerImageUrl = when {
            episode.isSpoilerHidden() -> {
                show.images?.getFanartUrl(Thumb)
            }
            else -> {
                episode.images?.getScreenshotUrl(Thumb)
                    .withFallback(show.images?.getFanartUrl(Thumb))
            }
        },
        footerContent = {
            EpisodeMetaFooter(
                episode = episode,
                mediaIcon = true,
            )
        },
    )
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
