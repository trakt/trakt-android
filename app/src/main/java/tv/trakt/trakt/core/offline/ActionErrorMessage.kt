package tv.trakt.trakt.core.offline

import android.content.res.Resources
import tv.trakt.trakt.core.offline.model.OfflineQueuedException
import tv.trakt.trakt.resources.R

/**
 * Snackbar text for a failed action. Null when the action was saved to the offline queue: that is
 * announced once for the whole app, so the caller stays silent.
 */
internal fun Exception.toActionErrorMessage(resources: Resources): String? {
    if (this is OfflineQueuedException) {
        return null
    }
    return resources.getString(R.string.error_text_unexpected_error_short)
}
