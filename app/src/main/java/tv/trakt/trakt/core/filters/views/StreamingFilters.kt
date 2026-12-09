package tv.trakt.trakt.core.filters.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.streamings.model.StreamingServiceOptions
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter.Availability
import tv.trakt.trakt.core.filters.views.dropdowns.DropdownMultiView
import tv.trakt.trakt.core.filters.views.dropdowns.DropdownOption
import tv.trakt.trakt.core.filters.views.dropdowns.DropdownView
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

private val ServiceIconSize = 20.dp

@Immutable
internal data class StreamingSelection(
    val availability: ImmutableList<Availability>?,
    val services: ImmutableList<String>?,
) {
    val isEmpty: Boolean
        get() = availability.isNullOrEmpty() && services.isNullOrEmpty()
}

@Immutable
private sealed interface StreamingChoice {
    data class Preset(
        val availability: Availability,
    ) : StreamingChoice

    data class Services(
        val slugs: List<String>,
    ) : StreamingChoice
}

@Composable
internal fun StreamingSimpleFilter(
    selection: StreamingSelection,
    options: StreamingServiceOptions?,
    onSelectionChange: (StreamingSelection) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val allOption = DropdownOption<StreamingChoice?>(null, stringResource(R.string.option_text_all))
    val presetOptions = presetOptions(options)
    val brandOptions = options?.top.orEmpty().map {
        DropdownOption<StreamingChoice?>(StreamingChoice.Services(it.slugs), it.name)
    }

    val preset = selection.availability?.firstOrNull()
    val services = selection.services.orEmpty()
    val value: DropdownOption<StreamingChoice?> = when {
        preset != null -> {
            DropdownOption(StreamingChoice.Preset(preset), stringResource(preset.displayStringRes))
        }
        services.isNotEmpty() -> {
            DropdownOption(
                raw = StreamingChoice.Services(options?.brandOf(services)?.slugs ?: services),
                displayString = options?.brandOf(services)?.name
                    ?: services.joinToString(", ") { options?.nameOf(it) ?: it },
            )
        }
        else -> {
            allOption
        }
    }

    DropdownView(
        header = stringResource(R.string.header_streaming),
        active = !selection.isEmpty,
        value = value,
        options = (listOf(allOption) + presetOptions + brandOptions).toImmutableList(),
        onOptionSelected = { option -> onSelectionChange(listOfNotNull(option.raw).toSelection()) },
        modifier = modifier,
        enabled = enabled,
        optionIcon = { choice -> StreamingChoiceIcon(choice, options) },
    )
}

@Composable
internal fun StreamingAdvancedFilter(
    selection: StreamingSelection,
    options: StreamingServiceOptions?,
    onSelectionChange: (StreamingSelection) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val servicesGroup = stringResource(R.string.header_streaming_services)
    val allOption = DropdownOption<StreamingChoice?>(null, stringResource(R.string.option_text_all))

    val selectedPresets = selection.availability.orEmpty().map {
        DropdownOption<StreamingChoice?>(StreamingChoice.Preset(it), stringResource(it.displayStringRes))
    }
    val selectedServices = selection.services.orEmpty().map { slug ->
        DropdownOption<StreamingChoice?>(
            raw = StreamingChoice.Services(listOf(slug)),
            displayString = options?.nameOf(slug) ?: slug,
            group = servicesGroup,
        )
    }
    val serviceOptions = options?.all.orEmpty().map {
        DropdownOption<StreamingChoice?>(StreamingChoice.Services(listOf(it.source)), it.name, servicesGroup)
    }

    val values = (selectedPresets + selectedServices).ifEmpty { listOf(allOption) }
    val allOptions = listOf(allOption) +
        presetOptions(options) +
        selectedServices.filterNot { it in serviceOptions } +
        serviceOptions

    DropdownMultiView(
        header = stringResource(R.string.header_streaming),
        active = !selection.isEmpty,
        values = remember(values) { values.toImmutableList() },
        options = allOptions.toImmutableList(),
        onOptionsSelected = { selected -> onSelectionChange(selected.mapNotNull { it.raw }.toSelection()) },
        modifier = modifier,
        enabled = enabled,
        optionIcon = { choice -> StreamingChoiceIcon(choice, options) },
    )
}

@Composable
private fun StreamingChoiceIcon(
    choice: StreamingChoice?,
    options: StreamingServiceOptions?,
) {
    if (choice is StreamingChoice.Services) {
        val source = options?.logoSourceOf(choice.slugs)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(ServiceIconSize)
                .background(
                    color = source?.color ?: TraktTheme.colors.dialogOnContainer,
                    shape = RoundedCornerShape(4.dp),
                )
                .padding(2.dp),
        ) {
            source?.images?.logo?.takeIf { it.isNotBlank() }?.let { logo ->
                AsyncImage(
                    model = "https://$logo",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun presetOptions(options: StreamingServiceOptions?): List<DropdownOption<StreamingChoice?>> {
    return Availability.entries
        .filter { it != Availability.MyFavorites || options?.hasFavorites != false }
        .map { DropdownOption(StreamingChoice.Preset(it), stringResource(it.displayStringRes)) }
}

private fun List<StreamingChoice>.toSelection(): StreamingSelection {
    val presets = filterIsInstance<StreamingChoice.Preset>().map { it.availability }
    val services = filterIsInstance<StreamingChoice.Services>().flatMap { it.slugs }.distinct()
    return StreamingSelection(
        availability = presets.takeIf { it.isNotEmpty() }?.toImmutableList(),
        services = services.takeIf { it.isNotEmpty() }?.toImmutableList(),
    )
}

@PreviewTraktLightDark
@Composable
private fun PreviewStreamingFilters() {
    TraktThemePreview {
        Column {
            StreamingFiltersPreviewContent()
        }
    }
}

@Composable
private fun StreamingFiltersPreviewContent() {
    run {
        val options = StreamingServiceOptions(
            top = persistentListOf(
                StreamingServiceOptions.Brand("Netflix", persistentListOf("netflix", "netflix_standard_with_ads")),
            ),
            hasFavorites = true,
        )
        StreamingSimpleFilter(
            selection = StreamingSelection(null, persistentListOf("netflix", "netflix_standard_with_ads")),
            options = options,
            onSelectionChange = {},
        )
        StreamingAdvancedFilter(
            selection = StreamingSelection(persistentListOf(Availability.Free), persistentListOf("netflix")),
            options = options,
            onSelectionChange = {},
        )
    }
}
