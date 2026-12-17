package tv.trakt.trakt.core.ratings.ui

import android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
import android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
import android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import tv.trakt.trakt.common.ui.composables.RatingDelight
import tv.trakt.trakt.common.ui.composables.RatingDelightCanvas
import tv.trakt.trakt.helpers.extensions.rememberAnimationsDisabled

// Separate window above everything else on screen, which lets all touches pass through.
private val OverlayPopupProperties = PopupProperties(
    flags = FLAG_NOT_FOCUSABLE or FLAG_NOT_TOUCHABLE or FLAG_LAYOUT_NO_LIMITS,
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
    excludeFromSystemGesture = false,
)

private object FullWindowPositionProvider : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset.Zero
}

@Composable
internal fun RatingDelightOverlay(
    delight: RatingDelight,
    origin: Offset,
    key: Any,
    modifier: Modifier = Modifier,
) {
    val animationsOff = rememberAnimationsDisabled()
    if (animationsOff) return

    // The anchor and the overlay can live in different windows, e.g. inside a popup.
    var anchorOnScreen by remember { mutableStateOf(Offset.Unspecified) }
    var overlayOnScreen by remember { mutableStateOf(Offset.Unspecified) }
    Spacer(
        modifier = modifier.onGloballyPositioned {
            anchorOnScreen = it.positionOnScreen()
        },
    )

    Popup(
        popupPositionProvider = FullWindowPositionProvider,
        properties = OverlayPopupProperties,
    ) {
        RatingDelightCanvas(
            delight = delight,
            key = key,
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    overlayOnScreen = it.positionOnScreen()
                },
            origin = {
                when {
                    anchorOnScreen.isUnspecified || overlayOnScreen.isUnspecified -> Offset.Unspecified
                    else -> anchorOnScreen - overlayOnScreen + origin
                }
            },
        )
    }
}
