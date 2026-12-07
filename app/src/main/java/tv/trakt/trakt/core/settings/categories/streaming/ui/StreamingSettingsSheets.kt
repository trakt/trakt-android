@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.settings.categories.streaming.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.ui.components.TraktBottomSheet

private const val SHEET_MAX_HEIGHT_FRACTION = 0.8F

@Composable
internal fun StreamingCountrySheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean,
    countries: ImmutableList<String>,
    current: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetScope = rememberCoroutineScope()
    val maxHeight = LocalWindowInfo.current.containerDpSize.height * SHEET_MAX_HEIGHT_FRACTION

    if (active) {
        TraktBottomSheet(
            sheetState = state,
            contentWindowInsets = { WindowInsets() },
            onDismiss = onDismiss,
        ) {
            StreamingCountryView(
                modifier = Modifier.heightIn(max = maxHeight),
                countries = countries,
                current = current,
                onSelect = { country ->
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onSelect(country)
                                onDismiss()
                            }
                        }
                },
            )
        }
    }
}

@Composable
internal fun FavoriteServicesSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean,
    country: String,
    sources: ImmutableList<StreamingSource>,
    current: Set<String>,
    onApply: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetScope = rememberCoroutineScope()
    val maxHeight = LocalWindowInfo.current.containerDpSize.height * SHEET_MAX_HEIGHT_FRACTION

    if (active) {
        TraktBottomSheet(
            sheetState = state,
            contentWindowInsets = { WindowInsets() },
            onDismiss = onDismiss,
        ) {
            FavoriteServicesView(
                modifier = Modifier.heightIn(max = maxHeight),
                country = country,
                sources = sources,
                current = current,
                onApply = { slugs ->
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onApply(slugs)
                                onDismiss()
                            }
                        }
                },
            )
        }
    }
}
