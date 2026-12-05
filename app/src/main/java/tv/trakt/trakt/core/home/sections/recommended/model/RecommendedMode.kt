package tv.trakt.trakt.core.home.sections.recommended.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import tv.trakt.trakt.resources.R

internal enum class RecommendedMode(
    val value: String,
    @param:StringRes val displayRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    OutNow(
        value = "out-now",
        displayRes = R.string.button_text_recommended_mode_out_now,
        iconRes = R.drawable.ic_calendar,
    ),
    ComingSoon(
        value = "coming-soon",
        displayRes = R.string.button_text_recommended_mode_coming_soon,
        iconRes = R.drawable.ic_calendar_upcoming,
    ),
}
