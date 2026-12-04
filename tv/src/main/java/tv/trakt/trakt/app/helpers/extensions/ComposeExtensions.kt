package tv.trakt.trakt.app.helpers.extensions

import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import tv.trakt.trakt.app.common.ui.mediacards.HorizontalMediaSkeletonCard
import tv.trakt.trakt.app.common.ui.mediacards.VerticalMediaSkeletonCard

internal fun LazyListScope.emptyFocusListItems() {
    items(count = 8) {
        HorizontalMediaSkeletonCard(
            modifier = Modifier
                .alpha(0F)
                .focusProperties { canFocus = false }
                .focusable(false),
        )
    }
}

internal fun LazyListScope.emptyFocusListVerticalItems() {
    items(count = 8) {
        VerticalMediaSkeletonCard(
            modifier = Modifier
                .alpha(0F)
                .focusProperties { canFocus = false }
                .focusable(false),
        )
    }
}

internal fun FocusRequester.requestSafeFocus() {
    val _ = runCatching {
        requestFocus()
    }
}
