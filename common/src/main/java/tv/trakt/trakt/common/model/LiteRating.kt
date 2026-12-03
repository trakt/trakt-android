package tv.trakt.trakt.common.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import tv.trakt.trakt.common.ui.theme.colors.Red500
import tv.trakt.trakt.resources.R

enum class LiteRating(
    @param:DrawableRes val iconRes: Int,
    val tint: Color,
) {
    Like(R.drawable.ic_thumb_up_fill, Color.Companion.White),
    Dislike(R.drawable.ic_thumb_down_fill, Color.Companion.White),
    Love(R.drawable.ic_heart_on, Red500),
    ;

    companion object {
        fun fromValue(value: Int): LiteRating {
            return when (value.coerceIn(0..10)) {
                in 0..5 -> Dislike
                in 6..8 -> Like
                in 9..10 -> Love
                else -> throw IllegalArgumentException("Invalid rating value: $value")
            }
        }
    }
}
