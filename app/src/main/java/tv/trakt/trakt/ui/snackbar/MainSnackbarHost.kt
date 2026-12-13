package tv.trakt.trakt.ui.snackbar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontWeight.Companion.W700
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import tv.trakt.trakt.LocalBottomBarVisibility
import tv.trakt.trakt.LocalCheckInVisibility
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.core.main.ui.offline.OfflineBannerHeight
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import kotlin.time.Duration.Companion.seconds

internal val ShortSnackDuration = 2.5.seconds
internal val LongSnackDuration = 5.seconds

@Composable
internal fun MainSnackbarHost(
    snackbarHostState: SnackbarHostState,
    checkInVisible: Boolean,
    ratePromptVisible: Boolean,
    offlineVisible: Boolean,
) {
    val localBottomBarVisibility = LocalBottomBarVisibility.current
    val localCheckInVisibility = LocalCheckInVisibility.current

    val padding = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding()
        .plus(12.dp)
        .plus(
            when {
                localBottomBarVisibility.value -> TraktTheme.size.navigationBarHeight
                else -> 0.dp
            },
        )
        .plus(
            when {
                checkInVisible && localCheckInVisibility.value -> TraktTheme.size.navigationPromptHeight
                else -> 0.dp
            },
        )
        .plus(
            when {
                ratePromptVisible -> TraktTheme.size.navigationPromptHeight
                else -> 0.dp
            },
        )
        .plus(
            when {
                offlineVisible && localBottomBarVisibility.value -> OfflineBannerHeight + 6.dp
                else -> 0.dp
            },
        )

    val currentSnackbarData = snackbarHostState.currentSnackbarData
    var snackbarDataToShow by remember { mutableStateOf<SnackbarData?>(null) }
    val initialOffset = LocalDensity.current.run { 12.dp.roundToPx() }

    LaunchedEffect(currentSnackbarData) {
        if (currentSnackbarData != null) {
            snackbarDataToShow = currentSnackbarData
            when (val duration = currentSnackbarData.visuals.duration) {
                SnackbarDuration.Indefinite -> {
                    // Stays until action tapped or dismissed
                }
                else -> {
                    delay(
                        when (duration) {
                            SnackbarDuration.Long -> LongSnackDuration
                            else -> ShortSnackDuration
                        },
                    )
                    currentSnackbarData.dismiss()
                }
            }
        }
    }

    AnimatedVisibility(
        visible = currentSnackbarData != null,
        enter = fadeIn(tween(300)) + slideInVertically(initialOffsetY = { initialOffset }),
        exit = fadeOut(tween(100)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            snackbarDataToShow?.let { data ->
                key(data) {
                    SwipeToDismissBox(
                        state = rememberSwipeToDismissBoxState(),
                        backgroundContent = {},
                        onDismiss = { data.dismiss() },
                        modifier = Modifier
                            .padding(bottom = padding)
                            .padding(horizontal = 16.dp)
                            .align(Alignment.BottomCenter),
                    ) {
                        when (val visuals = data.visuals) {
                            is WatchlistAddedVisuals -> {
                                WatchlistAddedCard(
                                    visuals = visuals,
                                    onChangeListClick = data::performAction,
                                    onDismiss = data::dismiss,
                                )
                            }
                            else -> {
                                MainSnackbar(
                                    message = visuals.message,
                                    actionLabel = visuals.actionLabel,
                                    onActionClick = data::performAction,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainSnackbar(
    message: String,
    actionLabel: String?,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Snackbar(
        shape = RoundedCornerShape(16.dp),
        containerColor = TraktTheme.colors.snackbarContainer,
        contentColor = TraktTheme.colors.snackbarContent,
        action = actionLabel?.let { label ->
            {
                Text(
                    text = label,
                    color = TraktTheme.colors.snackbarContent,
                    style = TraktTheme.typography.buttonTertiary.copy(
                        fontWeight = W700,
                        letterSpacing = 0.01.em,
                    ),
                    modifier = Modifier
                        .padding(vertical = 16.dp)
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .onClick(onClick = onActionClick)
                        .border(
                            width = 1.dp,
                            color = TraktTheme.colors.textSecondary,
                            shape = RoundedCornerShape(100),
                        )
                        .padding(
                            horizontal = 12.dp,
                            vertical = 8.dp,
                        ),
                )
            }
        },
        modifier = modifier,
    ) {
        Text(
            text = message,
            color = TraktTheme.colors.snackbarContent,
            maxLines = 10,
            style = TraktTheme.typography.paragraph.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.W500,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Column(
            verticalArrangement = Arrangement.spacedBy(TraktTheme.spacing.mainListVerticalSpace),
            modifier = Modifier.padding(TraktTheme.spacing.mainPageHorizontalSpace),
        ) {
            MainSnackbar(
                message = stringResource(R.string.text_info_history_removed),
                actionLabel = null,
                onActionClick = {},
            )
            MainSnackbar(
                message = stringResource(R.string.text_info_update_downloaded),
                actionLabel = stringResource(R.string.button_text_install),
                onActionClick = {},
            )
        }
    }
}
