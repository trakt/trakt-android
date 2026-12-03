@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.ui.components.dateselection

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import timber.log.Timber
import tv.trakt.trakt.common.model.CustomDate
import tv.trakt.trakt.common.model.DateSelectionResult
import tv.trakt.trakt.common.model.Now
import tv.trakt.trakt.common.model.ReleaseDate
import tv.trakt.trakt.common.model.UnknownDate
import tv.trakt.trakt.core.notifications.data.work.ScheduleNotificationsWorker
import tv.trakt.trakt.ui.components.TraktBottomSheet
import tv.trakt.trakt.ui.components.dateselection.otherdatepicker.OtherDatePickerSheet
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun DateSelectionSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    viewModel: DateSelectionViewModel = koinViewModel(),
    active: Boolean = false,
    title: String,
    subtitle: String? = null,
    nowWatchingVisible: Boolean = false,
    onCheckIn: () -> Unit = {},
    onResult: (result: DateSelectionResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectionState by viewModel.state.collectAsStateWithLifecycle()

    var otherDatePicker by remember { mutableStateOf(false) }

    if (active) {
        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            DateSelectionView(
                title = title,
                subtitle = subtitle,
                nowWatchingVisible = nowWatchingVisible,
                nowWatchingEnabled = !selectionState.hasActiveCheckIn,
                onNowWatchingClick = {
                    scope.dismissWithAction(
                        sheet = state,
                        action = { onCheckIn() },
                        onDismiss = onDismiss,
                    )
                },
                onNowClick = {
                    scope.dismissWithAction(
                        sheet = state,
                        action = { onResult(Now) },
                        onDismiss = onDismiss,
                    )
                },
                onReleaseClick = {
                    scope.dismissWithAction(
                        sheet = state,
                        action = { onResult(ReleaseDate) },
                        onDismiss = onDismiss,
                    )
                },
                onOtherClick = {
                    otherDatePicker = true
                },
                onUnknownClick = {
                    scope.dismissWithAction(
                        sheet = state,
                        action = { onResult(UnknownDate) },
                        onDismiss = onDismiss,
                    )
                },
                onPermissionGranted = {
                    scope.launch {
                        state.hide()
                        viewModel.enableNotifications()
                        ScheduleNotificationsWorker.schedule(context.applicationContext)
                    }.invokeOnCompletion {
                        if (!state.isVisible) {
                            onCheckIn()
                        }
                    }
                },
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .padding(horizontal = 24.dp),
            )
        }
    }

    OtherDatePickerSheet(
        visible = otherDatePicker,
        title = title,
        subtitle = subtitle,
        onResult = { date ->
            otherDatePicker = false
            scope.dismissWithAction(
                sheet = state,
                action = {
                    onResult(CustomDate(date))
                    Timber.d("Selected date time: UTC=%s", date)
                },
                onDismiss = onDismiss,
            )
        },
        onDismiss = {
            otherDatePicker = false
        },
    )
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

@Preview(showBackground = true)
@Composable
private fun Preview() {
    TraktTheme {
        DateSelectionSheet(
            state = rememberBottomSheetState(
                initialValue = Hidden,
                enabledValues = setOf(Hidden, Expanded),
            ),
            title = "The Matrix",
            onResult = { },
            onCheckIn = { },
            onDismiss = { },
        )
    }
}
