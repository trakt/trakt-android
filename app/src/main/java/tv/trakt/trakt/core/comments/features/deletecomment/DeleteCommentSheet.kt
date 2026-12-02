@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.comments.features.deletecomment

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.snackbar.ShortSnackDuration
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeleteCommentSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    active: Boolean,
    commentId: TraktId?,
    isReply: Boolean = false,
    skipSnack: Boolean = false,
    onDeleted: (commentId: TraktId) -> Unit,
    onDismiss: () -> Unit,
) {
    val localSnack = LocalSnackbarState.current
    val localRes = LocalResources.current

    val sheetScope = rememberCoroutineScope()
    val viewModelKey = remember(active, commentId) { Random.nextInt().toString() }

    if (active && commentId != null) {
        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            DeleteCommentView(
                viewModel = koinViewModel(
                    key = viewModelKey,
                    parameters = {
                        parametersOf(commentId)
                    },
                ),
                isReply = isReply,
                onDelete = {
                    onDeleted(commentId)
                    sheetScope.dismissWithAction(
                        sheet = state,
                        onDismiss = onDismiss,
                        action = {
                            if (skipSnack) {
                                return@dismissWithAction
                            }
                            sheetScope.launch {
                                val job = sheetScope.launch {
                                    val message = when {
                                        isReply -> localRes.getString(R.string.text_info_reply_deleted)
                                        else -> localRes.getString(R.string.text_info_review_deleted)
                                    }
                                    localSnack.showSnackbar(message)
                                }
                                delay(ShortSnackDuration)
                                job.cancel()
                            }
                        },
                    )
                },
                onCancel = {
                    sheetScope.dismissWithAction(
                        sheet = state,
                        onDismiss = onDismiss,
                    )
                },
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
            )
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
