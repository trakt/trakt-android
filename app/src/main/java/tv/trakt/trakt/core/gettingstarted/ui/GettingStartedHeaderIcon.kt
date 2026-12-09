package tv.trakt.trakt.core.gettingstarted.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import kotlin.time.Duration.Companion.milliseconds

private val toastDuration = 1800.milliseconds
private val toastShape = RoundedCornerShape(100)
private val toastInset = 8.dp
private val toastRingSpace = 44.dp

@Immutable
internal data class GettingStartedHeader(
    val done: Int,
    val total: Int,
    val skipped: Int,
    val onClick: () -> Unit,
)

internal val LocalGettingStartedHeader = compositionLocalOf<GettingStartedHeader?> { null }

@Composable
internal fun GettingStartedHeaderIcon(
    header: GettingStartedHeader,
    modifier: Modifier = Modifier,
    initialToastVisible: Boolean = false,
) {
    var lastDone by rememberSaveable { mutableIntStateOf(header.done) }
    var toastVisible by remember { mutableStateOf(initialToastVisible) }

    LaunchedEffect(header.done) {
        val increased = header.done > lastDone
        lastDone = header.done
        if (!increased) return@LaunchedEffect
        toastVisible = true
        delay(toastDuration)
        toastVisible = false
    }

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier.zIndex(1F),
    ) {
        AnimatedVisibility(
            visible = toastVisible,
            enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
            modifier = Modifier.anchoredLeftOfEnd(),
        ) {
            StepToast(done = header.done, total = header.total)
        }

        GettingStartedRing(
            done = header.done,
            total = header.total,
            skipped = header.skipped,
            modifier = Modifier.onClick(onClick = header.onClick),
        )
    }
}

@Composable
private fun StepToast(
    done: Int,
    total: Int,
) {
    Text(
        text = stringResource(R.string.onboarding_toast_title, done, total),
        style = TraktTheme.typography.cardTitle,
        color = TraktTheme.colors.textPrimary,
        maxLines = 1,
        modifier = Modifier
            .shadow(TraktTheme.colors.shadowSmall, toastShape, clip = false)
            .background(TraktTheme.colors.navigationContainer, toastShape)
            .border(1.dp, TraktTheme.colors.accent.copy(alpha = 0.35F), toastShape)
            .padding(start = 16.dp, end = toastRingSpace, top = 12.dp, bottom = 12.dp),
    )
}

// Takes no layout space so the pill grows leftwards over the header without shifting it.
private fun Modifier.anchoredLeftOfEnd(): Modifier =
    layout { measurable, _ ->
        val placeable = measurable.measure(Constraints())
        layout(0, 0) {
            placeable.place(
                x = -placeable.width + toastInset.roundToPx(),
                y = -placeable.height / 2,
            )
        }
    }

@PreviewTraktLightDark
@Composable
private fun GettingStartedHeaderIconPreview() {
    TraktThemePreview {
        Box(
            modifier = Modifier.padding(start = 220.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
        ) {
            GettingStartedHeaderIcon(
                header = GettingStartedHeader(done = 2, total = 5, skipped = 1, onClick = {}),
                initialToastVisible = true,
            )
        }
    }
}
