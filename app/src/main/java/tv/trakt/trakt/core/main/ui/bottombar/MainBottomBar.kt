@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.main.ui.bottombar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush.Companion.verticalGradient
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.core.gettingstarted.GettingStartedState
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedActions
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedSheet
import tv.trakt.trakt.core.gettingstarted.ui.GettingStartedTracker
import tv.trakt.trakt.core.main.MainSearchStateHolder
import tv.trakt.trakt.core.main.MainState
import tv.trakt.trakt.core.main.model.NavigationItem
import tv.trakt.trakt.core.main.ui.checkin.MainCheckInView
import tv.trakt.trakt.core.main.ui.menubar.TraktMenuBar
import tv.trakt.trakt.core.main.ui.menubar.menuBarSideInset
import tv.trakt.trakt.core.main.ui.offline.MainOfflineView
import tv.trakt.trakt.core.main.ui.offline.OfflineState
import tv.trakt.trakt.core.main.ui.rateprompt.MainRatePromptView
import tv.trakt.trakt.core.main.ui.watchlistprompt.MainWatchlistPromptView
import tv.trakt.trakt.core.main.ui.watchlistprompt.WatchlistPrompt
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.ui.theme.TraktTheme

private val navigationBarBottomPadding = 12.dp

@Composable
internal fun MainBottomBar(
    visible: Boolean,
    state: MainState,
    offlineState: OfflineState,
    gettingStartedState: GettingStartedState,
    gettingStartedActions: GettingStartedActions,
    gettingStartedSheetVisible: Boolean,
    searchState: MainSearchStateHolder,
    ratePromptMedia: List<RatePromptMedia>,
    watchlistPrompt: WatchlistPrompt?,
    currentDestination: NavDestination?,
    modifier: Modifier = Modifier,
    onGettingStartedSheetDismiss: () -> Unit = {},
    onGettingStartedStepClick: (GettingStartedStep) -> Unit = {},
    onRatePromptMediaClick: (RatePromptMedia) -> Unit = {},
    onCheckInMediaClick: () -> Unit = {},
    onCheckInDismiss: () -> Unit = {},
    onMenuSelected: (NavigationItem) -> Unit = {},
    onProfileSelected: () -> Unit = {},
    onMenuReselected: () -> Unit = {},
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { it / 2 }),
        modifier = modifier,
    ) {
        val lightColors = TraktTheme.colors.isLight
        val bottomColor = TraktTheme.colors.backgroundPrimary
        val bottomGradient = remember(lightColors) {
            verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    bottomColor.copy(alpha = 0.75F),
                    bottomColor,
                ),
            )
        }
        val horizontalPadding = TraktTheme.spacing.mainPageHorizontalSpace + menuBarSideInset

        Column(
            verticalArrangement = spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth(TraktTheme.size.navigationBarRatio)
                .background(bottomGradient),
        ) {
            MainOfflineView(
                state = offlineState,
            )

            MainRatePromptView(
                ratePromptMedia = ratePromptMedia,
                onMediaClick = onRatePromptMediaClick,
            )

            MainWatchlistPromptView(
                prompt = watchlistPrompt,
            )

            GettingStartedTracker(
                state = gettingStartedState,
                onStopTracking = gettingStartedActions.onStopTracking,
                modifier = Modifier.padding(horizontal = horizontalPadding),
            )

            GettingStartedSheet(
                state = gettingStartedState,
                visible = gettingStartedSheetVisible,
                onDismiss = onGettingStartedSheetDismiss,
                onStepClick = onGettingStartedStepClick,
                onSkip = gettingStartedActions.onSkip,
                onUndoSkip = gettingStartedActions.onUndoSkip,
            )

            MainCheckInView(
                state = state,
                onMediaClick = onCheckInMediaClick,
                onDismiss = onCheckInDismiss,
            )

            TraktMenuBar(
                modifier = Modifier
                    .fillMaxWidth()
                    // An empty pointer input wins hit testing, so taps in the bar's gaps and insets skip the content underneath.
                    .pointerInput(Unit) {}
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = horizontalPadding)
                    .padding(bottom = navigationBarBottomPadding),
                currentDestination = currentDestination,
                enabled = visible,
                user = state.user,
                searchState = searchState,
                onSelected = onMenuSelected,
                onProfileSelected = onProfileSelected,
                onReselected = onMenuReselected,
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        MainBottomBar(
            visible = true,
            state = MainState(user = PreviewData.user1),
            offlineState = OfflineState(),
            gettingStartedState = GettingStartedState(),
            gettingStartedActions = GettingStartedActions(),
            gettingStartedSheetVisible = false,
            searchState = MainSearchStateHolder(),
            ratePromptMedia = emptyList(),
            watchlistPrompt = null,
            currentDestination = null,
        )
    }
}
