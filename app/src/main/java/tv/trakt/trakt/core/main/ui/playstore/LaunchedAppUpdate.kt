package tv.trakt.trakt.core.main.ui.playstore

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.Lifecycle.Event.ON_START
import androidx.lifecycle.compose.LifecycleEventEffect
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.ktx.AppUpdateResult
import com.google.android.play.core.ktx.AppUpdateResult.Available
import com.google.android.play.core.ktx.AppUpdateResult.Downloaded
import com.google.android.play.core.ktx.clientVersionStalenessDays
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.resources.R

private const val IN_APP_UPDATE_REQUEST_CODE = 4001
private const val IN_APP_UPDATE_STALENESS_DAYS = 5
private const val IN_APP_UPDATE_IMMEDIATE_PRIORITY = 4
private const val IN_APP_UPDATE_BLOCKING_PRIORITY = 5

@Composable
internal fun LaunchedAppUpdate(
    update: AppUpdateResult?,
    onCompleteUpdate: () -> Unit,
    onClearUpdate: () -> Unit,
    onRefreshUpdate: () -> Unit,
) {
    val localRes = LocalResources.current
    val localActivity = LocalActivity.current
    val localSnackbar = LocalSnackbarState.current

    var hasPromptedUpdate by rememberSaveable { mutableStateOf(false) }
    var hasPromptedDownload by rememberSaveable { mutableStateOf(false) }
    var hasStartedImmediateUpdate by rememberSaveable { mutableStateOf(false) }
    var hasLeftImmediateUpdate by rememberSaveable { mutableStateOf(false) }

    val immediateUpdateLauncher = rememberLauncherForActivityResult(StartIntentSenderForResult()) {
        hasLeftImmediateUpdate = true
        onRefreshUpdate()
    }

    LifecycleEventEffect(ON_START) {
        if (hasStartedImmediateUpdate) {
            onRefreshUpdate()
        }
    }

    LaunchedEffect(update) {
        when (update) {
            is Available -> {
                val updateInfo = update.updateInfo

                val priority = updateInfo.updatePriority()
                val isImmediate = priority >= IN_APP_UPDATE_IMMEDIATE_PRIORITY &&
                    updateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                val isStale = (updateInfo.clientVersionStalenessDays ?: -1) >= IN_APP_UPDATE_STALENESS_DAYS

                // A blocking update reopens as soon as the user leaves it; any other
                // immediate update waits for the next return to the foreground.
                val isJustDismissed = hasLeftImmediateUpdate && priority < IN_APP_UPDATE_BLOCKING_PRIORITY
                hasLeftImmediateUpdate = false

                when {
                    isImmediate && isJustDismissed -> {}
                    isImmediate -> {
                        hasStartedImmediateUpdate = true
                        update.startImmediateUpdate(immediateUpdateLauncher)
                    }
                    localActivity == null || hasPromptedUpdate -> {}
                    isStale && updateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                        hasPromptedUpdate = true
                        update.startFlexibleUpdate(localActivity, IN_APP_UPDATE_REQUEST_CODE)
                    }
                }
            }
            is Downloaded -> {
                if (!hasPromptedDownload) {
                    val result = localSnackbar.showSnackbar(
                        message = localRes.getString(R.string.text_info_update_downloaded),
                        actionLabel = localRes.getString(R.string.button_text_install),
                        duration = SnackbarDuration.Indefinite,
                    )

                    if (result == SnackbarResult.ActionPerformed) {
                        onCompleteUpdate()
                    } else {
                        onClearUpdate()
                    }

                    hasPromptedDownload = true
                }
            }
            else -> {}
        }
    }
}
