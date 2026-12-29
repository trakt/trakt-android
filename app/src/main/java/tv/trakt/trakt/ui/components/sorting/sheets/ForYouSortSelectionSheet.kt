@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.ui.components.sorting.sheets

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.sorting.SortOrder
import tv.trakt.trakt.common.model.sorting.SortType
import tv.trakt.trakt.common.model.sorting.Sorting

/**
 * Sort sheet for title lists. "For you" can be picked by VIPs and directors,
 * and opens the VIP page for free members. Signed-out users do not see it.
 */
@Composable
internal fun ForYouSortSelectionSheet(
    active: Boolean,
    selectedSorting: Sorting?,
    typeOptions: ImmutableList<SortType> = SortType.Standard,
    viewModel: ForYouSortViewModel = koinViewModel(),
    onResult: (sorting: Sorting) -> Unit,
    onVipClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user = state.user

    SortSelectionSheet(
        active = active,
        selectedType = selectedSorting?.type,
        selectedOrder = selectedSorting?.order,
        typeOptions = remember(typeOptions, user) {
            when {
                user.canSortForYou -> (typeOptions + SortType.ForYou).toImmutableList()
                else -> typeOptions
            }
        },
        lockedOptions = remember(user) {
            when {
                user == null || user.canSortForYou -> EmptyImmutableList
                else -> persistentListOf(SortType.ForYou)
            }
        },
        descriptionsVisible = true,
        onResult = { type, order ->
            onResult(
                Sorting(
                    type = type,
                    order = if (type.orderable) order else SortOrder.Desc,
                ),
            )
        },
        onLockedClick = onVipClick,
        onLockedSeen = viewModel::logUpsellSeen,
        onDismiss = onDismiss,
    )
}

private val User?.canSortForYou: Boolean
    get() = this != null && (isAnyVip || isDirector)
