package tv.trakt.trakt.core.settings.features.younify.model

import androidx.annotation.StringRes
import tv.trakt.trakt.resources.R
import tv.younify.sdk.connect.StreamingService

internal val StreamingService.linkStatus: LinkStatus
    get() {
        return when {
            link == null -> LinkStatus.Unlinked
            link?.isBroken == true -> LinkStatus.Broken
            else -> LinkStatus.Linked
        }
    }

internal enum class LinkStatus(
    @param:StringRes val displayTextRes: Int,
) {
    Linked(R.string.text_younify_status_linked),
    Unlinked(R.string.text_younify_status_unlinked),
    Broken(R.string.text_younify_status_broken),
}
