package tv.trakt.trakt.core.settings.categories.streaming.ui

import tv.trakt.trakt.common.helpers.extensions.countryFlag
import tv.trakt.trakt.common.helpers.extensions.countryLocale

internal fun countryLabel(country: String): String {
    return listOfNotNull(
        countryFlag(country),
        countryLocale(country).displayCountry,
    ).joinToString("  ")
}
