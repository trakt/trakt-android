@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.settings.categories.streaming

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.core.settings.categories.streaming.ui.FavoriteServicesSheet
import tv.trakt.trakt.core.settings.categories.streaming.ui.StreamingCountrySheet
import tv.trakt.trakt.core.settings.categories.streaming.ui.StreamingServiceLogo
import tv.trakt.trakt.core.settings.categories.streaming.ui.StreamingServiceLogoSkeleton
import tv.trakt.trakt.core.settings.categories.streaming.ui.countryLabel
import tv.trakt.trakt.core.settings.ui.SettingsSegmentedGroup
import tv.trakt.trakt.core.settings.ui.SettingsSubscreen
import tv.trakt.trakt.core.settings.ui.SettingsTextField
import tv.trakt.trakt.core.settings.ui.SettingsValueField
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.TertiaryButton

private const val FAVORITES_COLUMNS = 6

@Composable
internal fun StreamingSettingsScreen(
    viewModel: StreamingSettingsViewModel,
    onNavigateYounify: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var countrySheet by remember { mutableStateOf(false) }
    var favoritesSheet by remember { mutableStateOf(false) }

    StreamingSettingsContent(
        state = state,
        onCountryClick = { countrySheet = true },
        onFavoritesClick = { favoritesSheet = true },
        onRetryClick = viewModel::loadSources,
        onNavigateYounify = onNavigateYounify,
        onNavigateBack = onNavigateBack,
    )

    StreamingCountrySheet(
        active = countrySheet,
        countries = state.sources?.keys.orEmpty().toImmutableList(),
        current = state.country,
        onSelect = viewModel::updateCountry,
        onDismiss = { countrySheet = false },
    )

    FavoriteServicesSheet(
        active = favoritesSheet,
        country = state.country,
        sources = state.countrySources,
        current = state.favoriteSlugs,
        onApply = viewModel::updateFavorites,
        onDismiss = { favoritesSheet = false },
    )
}

@Composable
private fun StreamingSettingsContent(
    state: StreamingSettingsState,
    modifier: Modifier = Modifier,
    onCountryClick: () -> Unit = { },
    onFavoritesClick: () -> Unit = { },
    onRetryClick: () -> Unit = { },
    onNavigateYounify: () -> Unit = { },
    onNavigateBack: () -> Unit = { },
) {
    val sourcesLoaded = state.sources != null
    val editable = sourcesLoaded && !state.loading.isLoading

    SettingsSubscreen(
        title = stringResource(R.string.link_text_streaming_sync_settings),
        loading = state.loading.isLoading,
        onBackClick = onNavigateBack,
        modifier = modifier,
    ) {
        SettingsSegmentedGroup(
            title = stringResource(R.string.header_streaming_services),
        ) {
            item {
                SettingsValueField(
                    text = stringResource(R.string.label_streaming_country),
                    value = countryLabel(state.country),
                    enabled = editable,
                    onClick = onCountryClick,
                )
            }
            item {
                FavoriteServicesField(
                    favorites = state.favoriteSources,
                    skeletons = if (sourcesLoaded || state.sourcesFailed) 0 else state.favoriteSlugs.size,
                    failed = state.sourcesFailed,
                    enabled = editable,
                    onClick = onFavoritesClick,
                    onRetryClick = onRetryClick,
                )
            }
        }

        SettingsSegmentedGroup {
            item {
                SettingsTextField(
                    text = stringResource(R.string.header_streaming_sync),
                    description = stringResource(R.string.description_streaming_sync),
                    onClick = onNavigateYounify,
                )
            }
        }
    }
}

@Composable
private fun FavoriteServicesField(
    favorites: List<StreamingSource>,
    skeletons: Int,
    failed: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onRetryClick: () -> Unit,
) {
    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = Modifier.onClick(
            enabled = enabled,
            onClick = onClick,
        ),
    ) {
        SettingsTextField(
            text = stringResource(R.string.label_favorites),
            description = stringResource(R.string.description_streaming_services),
            enabled = enabled,
            onClick = onClick,
        )

        if (failed) {
            TertiaryButton(
                text = stringResource(R.string.button_text_retry),
                onClick = onRetryClick,
            )
        }

        val tiles: List<StreamingSource?> = favorites + List(skeletons) { null }
        for (row in tiles.chunked(FAVORITES_COLUMNS)) {
            Row(horizontalArrangement = spacedBy(8.dp)) {
                for (source in row) {
                    if (source == null) {
                        StreamingServiceLogoSkeleton(
                            modifier = Modifier.weight(1F),
                        )
                    } else {
                        StreamingServiceLogo(
                            source = source,
                            modifier = Modifier.weight(1F),
                        )
                    }
                }
                repeat(FAVORITES_COLUMNS - row.size) {
                    Spacer(Modifier.weight(1F))
                }
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        StreamingSettingsContent(
            state = StreamingSettingsState(),
        )
    }
}
