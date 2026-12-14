package tv.trakt.trakt.core.main.ui.playstore

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.google.android.play.core.crossdeviceprompt.CrossDevicePromptManagerFactory
import com.google.android.play.core.crossdeviceprompt.model.CrossDevicePromptInstallationRequest
import timber.log.Timber
import tv.trakt.trakt.app.BuildConfig

@Composable
internal fun LaunchedInstallPrompt(
    installPrompt: Boolean,
    welcomeActive: Boolean,
    onPrompted: () -> Unit,
) {
    val localActivity = LocalActivity.current

    var hasPromptedInstall by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(welcomeActive, installPrompt) {
        if (BuildConfig.DEBUG || !installPrompt || welcomeActive || hasPromptedInstall) {
            return@LaunchedEffect
        }

        val activity = localActivity ?: return@LaunchedEffect
        hasPromptedInstall = true

        with(CrossDevicePromptManagerFactory.create(activity)) {
            requestInstallationPromptFlow(CrossDevicePromptInstallationRequest.create())
                .addOnSuccessListener { info ->
                    launchPromptFlow(activity, info)
                    onPrompted()
                    Timber.d("Cross-device install prompt launched")
                }
                .addOnFailureListener { error ->
                    Timber.d("Cross-device install prompt not shown: %s", error.message)
                }
        }
    }
}
