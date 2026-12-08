package tv.trakt.trakt.core.summary.related.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import tv.trakt.trakt.resources.R

internal enum class RelatedMode(
    val value: String,
    @param:StringRes val displayRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    Personal(
        value = "personal",
        displayRes = R.string.button_text_related_mode_personal,
        iconRes = R.drawable.ic_fingerprint,
    ),
    Standard(
        value = "standard",
        displayRes = R.string.button_text_related_mode_standard,
        iconRes = R.drawable.ic_recent,
    ),
}
