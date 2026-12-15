@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.share.panel

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import timber.log.Timber
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.core.share.ShareSheet
import tv.trakt.trakt.core.share.model.ShareMethod
import tv.trakt.trakt.core.share.model.ShareTarget
import tv.trakt.trakt.core.share.model.telegramShareUrl
import tv.trakt.trakt.core.share.model.whatsAppShareUrl
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.LocalSheetDismiss
import tv.trakt.trakt.ui.components.TraktBottomSheet
import kotlin.random.Random.Default.nextInt

@Composable
internal fun SharePanelSheet(
    target: ShareTarget?,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
) {
    val resources = LocalResources.current
    val snackbar = LocalSnackbarState.current
    val scope = rememberCoroutineScope()

    var imageTarget by remember { mutableStateOf<ShareTarget.Image?>(null) }

    if (target != null) {
        val viewModelKey = remember(target) { nextInt().toString() }

        TraktBottomSheet(
            sheetState = sheetState,
            onDismiss = onDismiss,
        ) {
            SharePanelContent(
                viewModel = koinViewModel(
                    key = viewModelKey,
                    parameters = { parametersOf(target) },
                ),
                onImageClick = { imageTarget = target.image },
                onCopied = {
                    // Android 13+ shows its own clipboard confirmation overlay.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch {
                            snackbar.showSnackbar(
                                message = resources.getString(R.string.text_share_link_copied),
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                },
            )
        }
    }

    ShareSheet(
        active = imageTarget != null,
        mediaSlug = imageTarget?.slug,
        mediaType = imageTarget?.type,
        onDismiss = { imageTarget = null },
    )
}

@Composable
private fun SharePanelContent(
    viewModel: SharePanelViewModel,
    onImageClick: () -> Unit,
    onCopied: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val dismissSheet = LocalSheetDismiss.current

    fun share(
        method: ShareMethod?,
        intent: (title: String, url: String) -> Intent,
    ) {
        val url = state.url ?: return
        if (context.tryStartActivity(intent(state.target.title, url))) {
            viewModel.onShared(method)
            dismissSheet {}
        }
    }

    SharePanelView(
        state = state,
        onWhatsAppClick = {
            share(ShareMethod.WhatsApp) { title, url ->
                Intent(Intent.ACTION_VIEW, whatsAppShareUrl(title, url).toUri())
            }
        },
        onTelegramClick = {
            share(ShareMethod.Telegram) { title, url ->
                Intent(Intent.ACTION_VIEW, telegramShareUrl(title, url).toUri())
            }
        },
        onCopyLinkClick = {
            state.url?.let { url ->
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(state.target.title, url)))
                    viewModel.onShared(ShareMethod.CopyLink)
                    dismissSheet(onCopied)
                }
            }
        },
        onImageClick = { dismissSheet(onImageClick) },
        onShareViaClick = {
            share(method = null) { title, url ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, url)
                }
                Intent.createChooser(intent, title)
            }
        },
        modifier = Modifier
            .padding(bottom = 24.dp)
            .padding(horizontal = 24.dp),
    )
}

private fun Context.tryStartActivity(intent: Intent): Boolean {
    return try {
        startActivity(intent)
        true
    } catch (error: ActivityNotFoundException) {
        Timber.recordError(error)
        false
    }
}
