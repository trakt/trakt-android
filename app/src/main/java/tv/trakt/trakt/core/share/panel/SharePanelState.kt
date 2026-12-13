package tv.trakt.trakt.core.share.panel

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.core.share.model.ShareTarget

@Immutable
internal data class SharePanelState(
    val target: ShareTarget,
    val url: String? = null,
)
