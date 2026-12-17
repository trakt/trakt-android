package tv.trakt.trakt.wear.core.checkin.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.wear.ui.theme.TraktTheme
import kotlin.math.abs

private const val STARS_COUNT = 5

// Five stars in a row must fit the width of a small round screen.
private val starSize = 30.dp
private val contentSpacing = 8.dp

private enum class RatingGesture {
    Tap,
    Drag,
    Scroll,
}

/**
 * Star rating on the 1-10 scale, 0 meaning no rating. Tapping a star rates it full and tapping it
 * again drops it to a half. Dragging along the stars follows the finger in half steps, and dragging
 * past the first star removes the rating.
 */
@Composable
internal fun CheckInRatingView(
    rating: Int,
    modifier: Modifier = Modifier,
    onRateClick: (Int) -> Unit = {},
) {
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val currentRating by rememberUpdatedState(rating)
    val currentOnRateClick by rememberUpdatedState(onRateClick)

    var dragRating by remember { mutableStateOf<Int?>(null) }
    val displayRating = dragRating ?: rating

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(contentSpacing, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize(),
    ) {
        // A finger on the stars hides everything below it, so the dragged value shows above them.
        Text(
            text = when (val dragged = dragRating) {
                null -> stringResource(R.string.header_rate_now)
                0 -> stringResource(R.string.text_no_rating)
                else -> UserRating.getSlug(dragged / 2F, resources)
            },
            style = MaterialTheme.typography.bodyExtraSmall,
            color = when (dragRating) {
                null -> TraktTheme.colors.textSecondary
                else -> TraktTheme.colors.textPrimary
            },
            maxLines = 1,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.pointerInput(isRtl) {
                detectRatingGestures(
                    isRtl = isRtl,
                    onDrag = { dragged ->
                        if (dragged != null && dragged != dragRating) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                        dragRating = dragged
                    },
                    onTap = { tapped ->
                        val fullRating = (tapped + 1) / 2 * 2
                        currentOnRateClick(if (currentRating == fullRating) fullRating - 1 else fullRating)
                    },
                    onRate = { currentOnRateClick(it) },
                )
            },
        ) {
            repeat(STARS_COUNT) { index ->
                val fullRating = (index + 1) * 2
                Icon(
                    painter = painterResource(
                        when {
                            displayRating >= fullRating -> R.drawable.ic_star_trakt_on
                            displayRating == fullRating - 1 -> R.drawable.ic_star_trakt_half
                            else -> R.drawable.ic_star_trakt_off
                        },
                    ),
                    contentDescription = null,
                    tint = TraktTheme.colors.textPrimary,
                    modifier = Modifier.size(starSize),
                )
            }
        }
        Text(
            text = when {
                rating > 0 -> UserRating.getSlug(rating / 2F, resources)
                else -> stringResource(R.string.text_rate_prompt_1)
            },
            style = MaterialTheme.typography.bodySmall,
            color = TraktTheme.colors.textPrimary,
            maxLines = 2,
        )
    }
}

private suspend fun PointerInputScope.detectRatingGestures(
    isRtl: Boolean,
    onDrag: (Int?) -> Unit,
    onTap: (Int) -> Unit,
    onRate: (Int) -> Unit,
) {
    val starPx = starSize.toPx()
    val rowPx = starPx * STARS_COUNT

    fun ratingAt(rawX: Float): Int {
        val x = if (isRtl) rowPx - rawX else rawX
        if (x < 0F) {
            return 0
        }

        val index = (x / starPx).toInt().coerceIn(0, STARS_COUNT - 1)
        val isHalf = x - index * starPx < starPx / 2
        return (index + 1) * 2 - if (isHalf) 1 else 0
    }

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        when (awaitRatingGesture(down)) {
            RatingGesture.Scroll -> {
                return@awaitEachGesture
            }
            RatingGesture.Tap -> {
                onTap(ratingAt(down.position.x))
            }
            RatingGesture.Drag -> {
                val start = currentEvent.changes.firstOrNull { it.id == down.id }?.position ?: down.position
                var dragged = ratingAt(start.x)
                onDrag(dragged)

                val completed = horizontalDrag(down.id) { change ->
                    change.consume()
                    dragged = ratingAt(change.position.x)
                    onDrag(dragged)
                }

                onDrag(null)
                if (completed) {
                    onRate(dragged)
                }
            }
        }
    }
}

// A vertical move belongs to the pager, so only a horizontal one starts a rating drag.
private suspend fun AwaitPointerEventScope.awaitRatingGesture(down: PointerInputChange): RatingGesture {
    val touchSlop = viewConfiguration.touchSlop
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
            ?: return RatingGesture.Scroll

        if (!change.pressed) {
            return RatingGesture.Tap
        }
        if (abs(change.position.x - down.position.x) > touchSlop) {
            change.consume()
            return RatingGesture.Drag
        }
        if (abs(change.position.y - down.position.y) > touchSlop) {
            return RatingGesture.Scroll
        }
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun Preview() {
    TraktTheme {
        CheckInRatingView(rating = 7)
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewUnrated() {
    TraktTheme {
        CheckInRatingView(rating = 0)
    }
}
