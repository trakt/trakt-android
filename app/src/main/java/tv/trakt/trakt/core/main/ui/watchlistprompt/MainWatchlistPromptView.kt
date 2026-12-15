package tv.trakt.trakt.core.main.ui.watchlistprompt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import tv.trakt.trakt.core.main.ui.menubar.menuBarSideInset
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun ColumnScope.MainWatchlistPromptView(prompt: WatchlistPrompt?) {
    AnimatedVisibility(
        visible = prompt != null,
        enter = fadeIn(tween(250)) + slideInVertically(initialOffsetY = { it / 10 }),
        exit = fadeOut(tween(200)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace + menuBarSideInset),
    ) {
        prompt?.let {
            key(it) {
                WatchlistPromptCard(prompt = it)
            }
        }
    }
}
