package tv.trakt.trakt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import tv.trakt.trakt.ui.theme.TraktTheme

/** Hides the enclosing [TraktBottomSheet], then runs the given action. */
internal val LocalSheetDismiss = staticCompositionLocalOf<(then: () -> Unit) -> Unit> { { it() } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TraktBottomSheet(
    sheetState: SheetState,
    modifier: Modifier = Modifier,
    containerColor: Color = TraktTheme.colors.dialogContainer,
    contentColor: Color = TraktTheme.colors.dialogContent,
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    handle: Boolean = true,
    onDismiss: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val dismiss = remember(sheetState) {
        { then: () -> Unit ->
            scope.launch { sheetState.hide() }
                .invokeOnCompletion {
                    if (!sheetState.isVisible) {
                        currentOnDismiss()
                        then()
                    }
                }
            Unit
        }
    }

    ModalBottomSheet(
        modifier = modifier,
        sheetState = sheetState,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
        scrimColor = Color.Black.copy(alpha = 0.66F),
        onDismissRequest = onDismiss,
        dragHandle = if (handle) {
            {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 12.dp)
                        .background(
                            color = TraktTheme.colors.dialogContent,
                            shape = RoundedCornerShape(100),
                        )
                        .size(36.dp, 4.dp)
                        .clickable(
                            onClick = { },
                            indication = null,
                            interactionSource = null,
                        ),
                )
            }
        } else {
            null
        },
    ) {
        // Set light system bars appearance fix for dialogs
        // https://issuetracker.google.com/issues/374013416
        val view = LocalView.current
        (view.parent as? DialogWindowProvider)?.window?.let { window ->
            LaunchedEffect(Unit) {
                window.isNavigationBarContrastEnforced = false
            }

            SideEffect {
                with(WindowCompat.getInsetsController(window, view)) {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }

        CompositionLocalProvider(LocalSheetDismiss provides dismiss) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
private fun TraktBottomSheetPreview() {
    TraktTheme {
        TraktBottomSheet(
            sheetState = rememberBottomSheetState(
                initialValue = Hidden,
                enabledValues = setOf(Hidden, Expanded),
            ),
        ) {
            Text(text = "Sample bottom sheet")
        }
    }
}
