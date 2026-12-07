package tv.trakt.trakt.core.settings.categories.streaming.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.InputField
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.buttons.TertiaryButton
import tv.trakt.trakt.ui.theme.TraktTheme

private const val GRID_COLUMNS = 4

@Composable
internal fun FavoriteServicesView(
    country: String,
    sources: ImmutableList<StreamingSource>,
    current: Set<String>,
    modifier: Modifier = Modifier,
    onApply: (Set<String>) -> Unit = { },
) {
    val initial = remember(current, sources) {
        val active = sources.map { it.source }.toSet()
        current.filter { it in active }.toSet()
    }
    var selected by remember { mutableStateOf(initial) }
    val filterState = rememberTextFieldState()
    val bottomPadding = 24.dp + WindowInsets.navigationBars
        .union(WindowInsets.ime)
        .asPaddingValues()
        .calculateBottomPadding()

    val term = filterState.text.trim().toString()
    val visible = remember(sources, initial, term) {
        sources
            .filter { it.name.contains(term, ignoreCase = true) }
            .partition { it.source in initial }
    }
    val (favorites, others) = visible

    val onToggle: (String) -> Unit = { slug ->
        selected = when (slug) {
            in selected -> selected - slug
            else -> selected + slug
        }
    }

    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = modifier
            .verticalScroll(
                state = rememberScrollState(),
                overscrollEffect = null,
            )
            .padding(horizontal = 24.dp)
            .padding(bottom = bottomPadding),
    ) {
        Row(
            horizontalArrangement = spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TraktHeader(
                title = stringResource(R.string.label_favorites),
                subtitle = stringResource(
                    R.string.text_services_selected,
                    selected.size.toString(),
                    sources.size.toString(),
                    countryLabel(country),
                ).replace("·", " • "),
                modifier = Modifier.weight(1F),
            )

            TertiaryButton(
                text = stringResource(R.string.button_text_apply),
                enabled = selected != initial,
                onClick = { onApply(selected) },
            )
        }

        InputField(
            state = filterState,
            icon = painterResource(R.drawable.ic_search_off),
            placeholder = stringResource(R.string.input_placeholder_filter_services),
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        )

        if (favorites.isEmpty() && others.isEmpty()) {
            Text(
                text = stringResource(R.string.text_no_services_match_filter),
                style = TraktTheme.typography.paragraphSmall,
                color = TraktTheme.colors.textSecondary,
            )
        }

        ServicesGrid(
            sources = favorites,
            selected = selected,
            onToggle = onToggle,
        )

        if (favorites.isNotEmpty() && others.isNotEmpty()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = TraktTheme.colors.dialogOnContainer,
            )
        }

        ServicesGrid(
            sources = others,
            selected = selected,
            onToggle = onToggle,
        )
    }
}

@Composable
private fun ServicesGrid(
    sources: List<StreamingSource>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    if (sources.isNotEmpty()) {
        Column(verticalArrangement = spacedBy(10.dp)) {
            for (row in sources.chunked(GRID_COLUMNS)) {
                Row(horizontalArrangement = spacedBy(10.dp)) {
                    for (source in row) {
                        FavoriteServiceTile(
                            source = source,
                            selected = source.source in selected,
                            onClick = { onToggle(source.source) },
                            modifier = Modifier.weight(1F),
                        )
                    }
                    repeat(GRID_COLUMNS - row.size) {
                        Spacer(Modifier.weight(1F))
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteServiceTile(
    source: StreamingSource,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)

    Box(modifier = modifier) {
        StreamingServiceLogo(
            source = source,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 2.dp,
                    color = if (selected) TraktTheme.colors.accent else Color.Transparent,
                    shape = shape,
                )
                .onClick(
                    throttle = false,
                    onClick = onClick,
                ),
        )

        if (selected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(18.dp)
                    .background(TraktTheme.colors.accent, CircleShape),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        FavoriteServicesView(
            country = "us",
            sources = persistentListOf(
                StreamingSource(
                    source = "netflix",
                    name = "Netflix",
                    color = Color(0xFF000000),
                    images = StreamingSource.Images(logo = null, channel = null),
                ),
                StreamingSource(
                    source = "hulu",
                    name = "Hulu",
                    color = Color(0xFF1CE783),
                    images = StreamingSource.Images(logo = null, channel = null),
                ),
            ),
            current = setOf("netflix"),
        )
    }
}
