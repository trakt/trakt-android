@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.summary.awards

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.awards.AwardMedia
import tv.trakt.trakt.core.summary.awards.model.AwardGroup
import tv.trakt.trakt.core.summary.awards.ui.AwardsView
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.components.TraktHeader

private const val SHEET_MAX_HEIGHT_FRACTION = 0.8F

@Composable
internal fun AwardsSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean,
    groups: ImmutableList<AwardGroup>,
    mediaTitle: String,
    onPersonClick: (SlugId) -> Unit,
    onDismiss: () -> Unit,
    onMediaClick: (AwardMedia) -> Unit = {},
) {
    val sheetScope = rememberCoroutineScope()
    val maxHeight = LocalWindowInfo.current.containerDpSize.height * SHEET_MAX_HEIGHT_FRACTION

    if (active) {
        TraktBottomSheet(
            sheetState = state,
            contentWindowInsets = { WindowInsets() },
            onDismiss = onDismiss,
        ) {
            Column(
                verticalArrangement = spacedBy(24.dp),
                modifier = Modifier
                    .heightIn(max = maxHeight)
                    .verticalScroll(
                        state = rememberScrollState(),
                        overscrollEffect = null,
                    )
                    .padding(horizontal = 24.dp)
                    .padding(
                        bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                    ),
            ) {
                TraktHeader(
                    title = stringResource(R.string.header_smart_list_awards),
                    subtitle = mediaTitle,
                )

                AwardsView(
                    groups = groups,
                    onMediaClick = { media ->
                        sheetScope.dismissWithAction(
                            sheet = state,
                            onDismiss = onDismiss,
                            action = { onMediaClick(media) },
                        )
                    },
                    onPersonClick = { slug ->
                        sheetScope.dismissWithAction(
                            sheet = state,
                            onDismiss = onDismiss,
                            action = { onPersonClick(slug) },
                        )
                    },
                )
            }
        }
    }
}

private fun CoroutineScope.dismissWithAction(
    sheet: SheetState,
    action: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    launch {
        sheet.hide()
    }.invokeOnCompletion {
        if (!sheet.isVisible) {
            action()
            onDismiss()
        }
    }
}
