package tv.trakt.trakt.wear.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.toFontFamily
import androidx.wear.compose.material3.Typography
import tv.trakt.trakt.wear.R

private const val ROUNDNESS_AXIS = "ROND"
private const val ROUNDNESS_MAX = 100F

// The default styles ask for the device's Roboto Flex, which has no roundness axis.
internal val RoundedTypography = Typography().run {
    copy(
        displayLarge = displayLarge.rounded(),
        displayMedium = displayMedium.rounded(),
        displaySmall = displaySmall.rounded(),
        titleLarge = titleLarge.rounded(),
        titleMedium = titleMedium.rounded(),
        titleSmall = titleSmall.rounded(),
        labelLarge = labelLarge.rounded(),
        labelMedium = labelMedium.rounded(),
        labelSmall = labelSmall.rounded(),
        bodyLarge = bodyLarge.rounded(),
        bodyMedium = bodyMedium.rounded(),
        bodySmall = bodySmall.rounded(),
        bodyExtraSmall = bodyExtraSmall.rounded(),
        numeralExtraLarge = numeralExtraLarge.rounded(),
        numeralLarge = numeralLarge.rounded(),
        numeralMedium = numeralMedium.rounded(),
        numeralSmall = numeralSmall.rounded(),
        numeralExtraSmall = numeralExtraSmall.rounded(),
    )
}

private fun TextStyle.rounded(): TextStyle {
    val weight = fontWeight ?: FontWeight.Normal
    return copy(
        fontFamily = Font(
            resId = R.font.google_sans_flex,
            weight = weight,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight.weight),
                FontVariation.Setting(ROUNDNESS_AXIS, ROUNDNESS_MAX),
            ),
        ).toFontFamily(),
    )
}
