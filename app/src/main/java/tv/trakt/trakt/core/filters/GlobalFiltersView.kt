@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.filters

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktDark
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLight
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode.Advanced
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode.Simple
import tv.trakt.trakt.core.filters.views.GlobalFiltersAdvancedView
import tv.trakt.trakt.core.filters.views.GlobalFiltersSimpleView
import tv.trakt.trakt.helpers.extensions.TraktThemeLight
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.components.confirmation.RemoveConfirmationSheet
import tv.trakt.trakt.ui.theme.TraktTheme
import kotlin.time.Duration.Companion.milliseconds

internal val RowsSpacing = 8.dp
internal val ColumnsSpacing = 8.dp

@Composable
internal fun GlobalFiltersView(
    viewModel: GlobalFiltersViewModel,
    onUpdate: (GlobalFilter) -> Unit = { _ -> },
    onCreateSmartList: ((GlobalFilter) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsStateWithLifecycle()

    var confirmationSheet by remember { mutableStateOf(false) }

    Column {
        state.mode?.let {
            val viewModifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(horizontal = 24.dp)
                .padding(
                    bottom = when {
                        onCreateSmartList != null -> 16.dp
                        else -> 24.dp
                    },
                )

            when (it) {
                Simple -> {
                    GlobalFiltersSimpleView(
                        state = state,
                        onToggleMode = viewModel::applyMode,
                        onUpdateFilter = { filter, delay ->
                            scope.launch {
                                delay(if (delay) 100.milliseconds else 0.milliseconds)
                                viewModel.applyFilter(filter)
                                onUpdate(filter)
                            }
                        },
                        onResetFilter = {
                            scope.launch {
                                viewModel.applyFilter(
                                    GlobalFilter.Default.copy(
                                        mode = state.filter.mode,
                                    ),
                                )
                                onUpdate(GlobalFilter.Default)
                            }
                        },
                        modifier = viewModifier,
                    )
                }
                Advanced -> {
                    GlobalFiltersAdvancedView(
                        state = state,
                        onParentalGuideExpandedChange = viewModel::setParentalGuideExpanded,
                        onRatingsExpandedChange = viewModel::setRatingsExpanded,
                        onToggleMode = { mode ->
                            if (state.filter.isAdvancedActive) {
                                confirmationSheet = true
                            } else {
                                viewModel.applyMode(mode)
                            }
                        },
                        onUpdateFilter = { filter, delay ->
                            scope.launch {
                                delay(if (delay) 100.milliseconds else 0.milliseconds)
                                viewModel.applyFilter(filter)
                                onUpdate(filter)
                            }
                        },
                        onResetFilter = {
                            scope.launch {
                                viewModel.applyFilter(
                                    GlobalFilter.Default.copy(
                                        mode = state.filter.mode,
                                    ),
                                )
                                onUpdate(GlobalFilter.Default)
                            }
                        },
                        modifier = viewModifier,
                    )
                }
            }
        }

        if (onCreateSmartList != null) {
            PrimaryButton(
                text = stringResource(R.string.button_text_create_smart_list),
                icon = painterResource(R.drawable.ic_smart),
                iconSize = 20.dp,
                onClick = { onCreateSmartList(state.filter) },
                border = BorderStroke(1.dp, TraktTheme.colors.chipContainer),
                containerColor = Color.Transparent,
                contentColor = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
            )
        }
    }

    RemoveConfirmationSheet(
        active = confirmationSheet,
        onYes = {
            viewModel.applyMode(Simple)
            confirmationSheet = false
        },
        onNo = { confirmationSheet = false },
        title = stringResource(R.string.header_filters),
        message = stringResource(R.string.warning_prompt_simple_filters),
    )
}

@PreviewTraktDark
@Composable
private fun PreviewSimple() {
    TraktTheme {
        GlobalFiltersSimpleView(state = GlobalFiltersState())
    }
}

@PreviewTraktLight
@Composable
private fun PreviewSimpleLight() {
    TraktThemeLight {
        GlobalFiltersSimpleView(state = GlobalFiltersState())
    }
}

@PreviewTraktDark
@Composable
private fun PreviewAdvanced() {
    TraktTheme {
        GlobalFiltersAdvancedView(state = GlobalFiltersState())
    }
}

@PreviewTraktLight
@Composable
private fun PreviewAdvancedLight() {
    TraktThemeLight {
        GlobalFiltersAdvancedView(state = GlobalFiltersState())
    }
}
