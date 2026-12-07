package tv.trakt.trakt.core.filters.views.dropdowns

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.ui.theme.colors.Red400
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.CountBadge
import tv.trakt.trakt.ui.theme.TraktTheme

private val GroupedItemIndent = 12.dp

@Composable
internal fun <T> DropdownMultiView(
    header: String,
    values: ImmutableList<DropdownOption<T>>,
    active: Boolean,
    options: ImmutableList<DropdownOption<T>>,
    modifier: Modifier = Modifier,
    onOptionsSelected: (List<DropdownOption<T>>) -> Unit = {},
    enabled: Boolean = true,
    exclusion: DropdownExclusion<T>? = null,
    optionIcon: (@Composable (T) -> Unit)? = null,
) {
    var showMenu by remember { mutableStateOf(false) }

    val included = values.filter { it.raw != null }
    val excluded = exclusion?.values.orEmpty()
    val selected = included.isNotEmpty() || excluded.isNotEmpty()

    var expandedGroups by remember(showMenu) {
        mutableStateOf((included + excluded).mapNotNull { it.group }.toSet())
    }

    val excludedLabels = excluded.map {
        stringResource(R.string.option_text_excluded, it.displayString)
    }
    val selectionLabel = buildAnnotatedString {
        append(included.joinToString(", ") { it.displayString })
        excludedLabels.forEachIndexed { index, label ->
            if (index > 0 || included.isNotEmpty()) append(", ")
            withStyle(SpanStyle(color = if (TraktTheme.colors.isLight) Color.White else Red400)) { append(label) }
        }
    }

    Box(
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = when (active) {
                        true -> TraktTheme.colors.dropdownContainerActive
                        false -> TraktTheme.colors.dropdownContainer
                    },
                    shape = RoundedCornerShape(15.dp),
                )
                .padding(
                    horizontal = 13.dp,
                    vertical = 13.dp,
                )
                .onClick(enabled = enabled) {
                    showMenu = true
                },
        ) {
            Text(
                text = when {
                    selected -> selectionLabel
                    else -> buildAnnotatedString { append(header) }
                },
                style = TraktTheme.typography.buttonTertiary,
                color = when (active) {
                    true -> TraktTheme.colors.dropdownContentActive
                    false -> TraktTheme.colors.dropdownContent
                },
                maxLines = 1,
                overflow = Ellipsis,
            )
        }

        DropdownMenu(
            expanded = showMenu,
            containerColor = TraktTheme.colors.dropdownMenuContainer,
            shape = RoundedCornerShape(16.dp),
            onDismissRequest = {
                showMenu = false
            },
            offset = DpOffset(0.dp, (-4).dp),
            modifier = Modifier
                .align(Alignment.BottomEnd),
        ) {
            options.forEachIndexed { index, option ->
                val group = option.group
                if (group != null && group != options.getOrNull(index - 1)?.group) {
                    val groupExpanded = group in expandedGroups
                    DropdownGroupHeader(
                        title = group,
                        selectedCount = (included + excluded).count { it.group == group },
                        expanded = groupExpanded,
                        onClick = {
                            expandedGroups = when {
                                groupExpanded -> expandedGroups - group
                                else -> expandedGroups + group
                            }
                        },
                    )
                }

                if (group != null && group !in expandedGroups) {
                    return@forEachIndexed
                }

                val itemModifier = when (group) {
                    null -> Modifier
                    else -> Modifier.padding(start = GroupedItemIndent)
                }

                if (exclusion != null && option.raw != null) {
                    ExcludableMenuItem(
                        option = option,
                        modifier = itemModifier,
                        state = when (option) {
                            in included -> DropdownOptionState.Included
                            in excluded -> DropdownOptionState.Excluded
                            else -> null
                        },
                        onStateChange = { state ->
                            exclusion.onSelectionChange(
                                included.filterNot { it == option } +
                                    listOfNotNull(option.takeIf { state == DropdownOptionState.Included }),
                                excluded.filterNot { it == option } +
                                    listOfNotNull(option.takeIf { state == DropdownOptionState.Excluded }),
                            )
                        },
                    )
                    return@forEachIndexed
                }

                val checked = option in values && (option.raw != null || excluded.isEmpty())

                DropdownMenuItem(
                    modifier = itemModifier,
                    text = {
                        Row(
                            horizontalArrangement = spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (checked) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = TraktTheme.colors.textPrimary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            optionIcon?.invoke(option.raw)
                            Text(
                                text = option.displayString,
                                style = TraktTheme.typography.buttonTertiary,
                                color = when (checked) {
                                    true -> TraktTheme.colors.textPrimary
                                    false -> TraktTheme.colors.textSecondary
                                },
                            )
                        }
                    },
                    onClick = {
                        when {
                            option.raw == null -> {
                                when (exclusion) {
                                    null -> onOptionsSelected.invoke(emptyList())
                                    else -> exclusion.onSelectionChange(emptyList(), emptyList())
                                }
                                return@DropdownMenuItem
                            }
                            option in values -> {
                                onOptionsSelected.invoke(
                                    values.filterNot { it == option },
                                )
                            }
                            else -> {
                                onOptionsSelected.invoke(values + option)
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DropdownGroupHeader(
    title: String,
    selectedCount: Int,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .onClick(throttle = false, onClick = onClick)
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 14.dp,
                bottom = 10.dp,
            ),
    ) {
        Row(
            horizontalArrangement = spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false),
        ) {
            Text(
                text = title,
                style = TraktTheme.typography.buttonTertiary,
                color = TraktTheme.colors.textSecondary,
                modifier = Modifier.weight(1f, fill = false),
            )

            if (selectedCount > 0) {
                CountBadge(count = selectedCount)
            }
        }

        Icon(
            painter = painterResource(R.drawable.ic_arrow_dropdown),
            contentDescription = null,
            tint = TraktTheme.colors.textSecondary,
            modifier = Modifier
                .padding(start = 16.dp)
                .size(16.dp)
                .graphicsLayer {
                    rotationZ = if (expanded) 180F else 0F
                },
        )
    }
}

@Immutable
internal class DropdownExclusion<T>(
    val values: ImmutableList<DropdownOption<T>>,
    val onSelectionChange: (included: List<DropdownOption<T>>, excluded: List<DropdownOption<T>>) -> Unit,
)

private enum class DropdownOptionState {
    Included,
    Excluded,
}

@Composable
private fun <T> ExcludableMenuItem(
    option: DropdownOption<T>,
    state: DropdownOptionState?,
    onStateChange: (DropdownOptionState?) -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuItem(
        modifier = modifier,
        leadingIcon = {
            ExclusionToggle(
                icon = R.drawable.ic_plus,
                selected = state == DropdownOptionState.Included,
                selectedColor = TraktTheme.colors.accent,
                onClick = {
                    onStateChange(DropdownOptionState.Included.takeIf { state != it })
                },
            )
        },
        text = {
            Text(
                text = option.displayString,
                style = TraktTheme.typography.buttonTertiary,
                color = when (state) {
                    DropdownOptionState.Included -> TraktTheme.colors.accent
                    DropdownOptionState.Excluded -> Red400
                    null -> TraktTheme.colors.textSecondary
                },
                textDecoration = TextDecoration.LineThrough.takeIf {
                    state == DropdownOptionState.Excluded
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        trailingIcon = {
            ExclusionToggle(
                icon = R.drawable.ic_minus,
                selected = state == DropdownOptionState.Excluded,
                selectedColor = Red400,
                onClick = {
                    onStateChange(DropdownOptionState.Excluded.takeIf { state != it })
                },
            )
        },
        onClick = {
            onStateChange(DropdownOptionState.Included.takeIf { state == null })
        },
    )
}

@Composable
internal fun ExclusionToggle(
    @DrawableRes icon: Int,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .background(
                color = if (selected) selectedColor else Color.Transparent,
                shape = RoundedCornerShape(6.dp),
            )
            .onClick(throttle = false, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = when {
                selected -> TraktTheme.colors.textPrimaryOnAccent
                else -> TraktTheme.colors.textSecondary
            },
            modifier = Modifier.size(14.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewDropdownView() {
    TraktThemePreview {
        DropdownMultiView(
            header = "Genre",
            active = true,
            values = persistentListOf(
                DropdownOption(raw = "Action", displayString = "Action"),
                DropdownOption(raw = "Comedy", displayString = "Comedy"),
            ),
            options = persistentListOf(
                DropdownOption(raw = null, displayString = "All"),
                DropdownOption(raw = "Action", displayString = "Action"),
                DropdownOption(raw = "Comedy", displayString = "Comedy"),
            ),
            onOptionsSelected = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewDropdownViewInactive() {
    TraktThemePreview {
        DropdownMultiView(
            header = "Genre",
            active = false,
            values = persistentListOf(
                DropdownOption(raw = null, displayString = "All"),
            ),
            options = persistentListOf(
                DropdownOption(raw = null, displayString = "All"),
                DropdownOption(raw = "Action", displayString = "Action"),
                DropdownOption(raw = "Comedy", displayString = "Comedy"),
            ),
            onOptionsSelected = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewDropdownViewMixed() {
    TraktThemePreview {
        DropdownMultiView(
            header = "Genre",
            active = true,
            values = persistentListOf(
                DropdownOption(raw = "Action", displayString = "Action"),
            ),
            options = persistentListOf(
                DropdownOption(raw = null, displayString = "All"),
                DropdownOption(raw = "Action", displayString = "Action"),
                DropdownOption(raw = "Comedy", displayString = "Comedy"),
            ),
            exclusion = DropdownExclusion(
                values = persistentListOf(
                    DropdownOption(raw = "Comedy", displayString = "Comedy"),
                ),
                onSelectionChange = { _, _ -> },
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewDropdownViewExcluded() {
    TraktThemePreview {
        DropdownMultiView(
            header = "Country",
            active = true,
            values = persistentListOf(
                DropdownOption(raw = null, displayString = "All"),
            ),
            options = persistentListOf(
                DropdownOption(raw = null, displayString = "All"),
                DropdownOption(raw = "be", displayString = "Belgium"),
                DropdownOption(raw = "bd", displayString = "Bangladesh"),
            ),
            exclusion = DropdownExclusion(
                values = persistentListOf(
                    DropdownOption(raw = "be", displayString = "Belgium"),
                    DropdownOption(raw = "bd", displayString = "Bangladesh"),
                ),
                onSelectionChange = { _, _ -> },
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewExcludableMenuItems() {
    TraktThemePreview {
        Column(
            modifier = Modifier.background(TraktTheme.colors.dropdownMenuContainer),
        ) {
            listOf(
                DropdownOptionState.Included,
                DropdownOptionState.Excluded,
                null,
            ).forEach { state ->
                ExcludableMenuItem(
                    option = DropdownOption(raw = "be", displayString = "Belgium"),
                    state = state,
                    onStateChange = {},
                )
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewDropdownViewGrouped() {
    TraktThemePreview {
        DropdownMultiView(
            header = "Awards",
            active = true,
            values = persistentListOf(
                DropdownOption(raw = "oscar-best-picture", displayString = "Best Picture", group = "Oscars"),
            ),
            options = persistentListOf(
                DropdownOption(raw = null, displayString = "All"),
                DropdownOption(raw = "oscar-best-picture", displayString = "Best Picture", group = "Oscars"),
                DropdownOption(raw = "oscar-best-actor", displayString = "Best Actor", group = "Oscars"),
                DropdownOption(raw = "emmy-best-drama", displayString = "Best Drama", group = "Emmys"),
            ),
            exclusion = DropdownExclusion(
                values = persistentListOf(
                    DropdownOption(raw = "emmy-best-drama", displayString = "Best Drama", group = "Emmys"),
                ),
                onSelectionChange = { _, _ -> },
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewDropdownGroupHeader() {
    TraktThemePreview {
        Column(
            modifier = Modifier.background(TraktTheme.colors.dropdownMenuContainer),
        ) {
            listOf(
                Triple("Oscars", 0, false),
                Triple("Oscars", 0, true),
                Triple("Emmys", 2, false),
                Triple("Emmys", 2, true),
            ).forEach { (title, count, expanded) ->
                DropdownGroupHeader(
                    title = title,
                    selectedCount = count,
                    expanded = expanded,
                    onClick = {},
                )
            }
        }
    }
}
