package tv.trakt.trakt.core.comments.features.translation.external

import androidx.lifecycle.ViewModel
import tv.trakt.trakt.common.firebase.analytics.Analytics

internal class ExternalTranslationViewModel(
    private val analytics: Analytics,
) : ViewModel() {
    fun logTranslate(text: String) {
        analytics.comments.logCommentTranslate(
            characters = text.codePointCount(0, text.length),
        )
    }
}
