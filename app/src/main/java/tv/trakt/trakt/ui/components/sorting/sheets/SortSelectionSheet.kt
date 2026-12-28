@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.ui.components.sorting.sheets

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.model.sorting.SortOption
import tv.trakt.trakt.common.model.sorting.SortOrder
import tv.trakt.trakt.common.model.sorting.SortType
import tv.trakt.trakt.common.model.sorting.Sorting
import tv.trakt.trakt.ui.components.LocalSheetDismiss
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun SortSelectionSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean = false,
    selectedSorting: Sorting? = null,
    typeOptions: ImmutableList<SortType> = SortType.Standard,
    descriptionsVisible: Boolean = false,
    onResult: (sorting: Sorting) -> Unit,
    onDismiss: () -> Unit,
) {
    SortSelectionSheet(
        state = state,
        active = active,
        selectedType = selectedSorting?.type,
        selectedOrder = selectedSorting?.order,
        typeOptions = typeOptions,
        descriptionsVisible = descriptionsVisible,
        onResult = { type, order ->
            onResult(Sorting(type = type, order = order))
        },
        onDismiss = onDismiss,
    )
}

@Composable
internal fun <T : SortOption> SortSelectionSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean = false,
    selectedType: T?,
    selectedOrder: SortOrder?,
    typeOptions: ImmutableList<T>,
    lockedOptions: ImmutableList<T> = EmptyImmutableList,
    descriptionsVisible: Boolean = false,
    onResult: (type: T, order: SortOrder) -> Unit,
    onLockedClick: () -> Unit = {},
    onLockedSeen: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var currentType by remember(selectedType) {
        mutableStateOf(selectedType)
    }
    var currentOrder by remember(selectedOrder) {
        mutableStateOf(selectedOrder)
    }

    if (active) {
        TraktBottomSheet(
            sheetState = state,
            onDismiss = {
                val type = currentType
                val order = currentOrder
                if (type != null && order != null) {
                    onResult(type, order)
                }
                onDismiss()
            },
        ) {
            val dismissSheet = LocalSheetDismiss.current

            SortSelectionView(
                selectedType = currentType,
                selectedOrder = currentOrder,
                typeOptions = typeOptions,
                lockedOptions = lockedOptions,
                descriptionsVisible = descriptionsVisible,
                onSortClick = { type ->
                    if (currentType != null) {
                        currentType = type
                    }
                },
                onOrderClick = { order ->
                    if (currentOrder != null) {
                        currentOrder = order
                    }
                },
                onLockedClick = { dismissSheet(onLockedClick) },
                onLockedSeen = onLockedSeen,
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .padding(horizontal = 24.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview() {
    TraktTheme {
        SortSelectionSheet(
            state = rememberBottomSheetState(
                initialValue = Hidden,
                enabledValues = setOf(Hidden, Expanded),
            ),
            active = true,
            selectedSorting = Sorting.RecentlyAdded,
            onResult = { },
            onDismiss = { },
        )
    }
}
