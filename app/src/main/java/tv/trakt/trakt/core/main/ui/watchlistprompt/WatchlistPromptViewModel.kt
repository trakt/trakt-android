package tv.trakt.trakt.core.main.ui.watchlistprompt

import androidx.lifecycle.ViewModel
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.core.share.model.ShareTarget

internal class WatchlistPromptViewModel(
    target: ShareTarget,
    analytics: Analytics,
) : ViewModel() {
    init {
        analytics.logSharePrompt(
            source = target.source,
            type = target.type,
        )
    }
}
