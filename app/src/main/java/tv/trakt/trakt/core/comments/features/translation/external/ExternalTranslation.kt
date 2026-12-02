package tv.trakt.trakt.core.comments.features.translation.external

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.helpers.extensions.googleTranslateActivityInfo
import tv.trakt.trakt.common.helpers.extensions.openGoogleTranslate

/**
 * Returns an action that opens the given text in Google Translate, when installed.
 */
@Composable
internal fun rememberExternalTranslation(): (String) -> Unit {
    val context = LocalContext.current
    val viewModel: ExternalTranslationViewModel? = when {
        LocalInspectionMode.current -> null
        else -> koinViewModel()
    }

    return remember(context, viewModel) {
        { text ->
            val activityInfo = context.googleTranslateActivityInfo()
            if (activityInfo != null) {
                context.openGoogleTranslate(
                    activity = activityInfo,
                    text = text,
                )
                viewModel?.logTranslate(text)
            }
        }
    }
}
