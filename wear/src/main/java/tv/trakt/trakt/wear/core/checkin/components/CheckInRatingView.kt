package tv.trakt.trakt.wear.core.checkin.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.model.reactions.MediaReaction
import tv.trakt.trakt.common.ui.composables.PopcornBurst
import tv.trakt.trakt.common.ui.composables.RatingDelight
import tv.trakt.trakt.common.ui.composables.RatingDelightCanvas
import tv.trakt.trakt.common.ui.composables.ratingDelight
import tv.trakt.trakt.common.ui.theme.colors.Red500
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.wear.ui.theme.TraktTheme
import kotlin.math.abs

private const val STARS_COUNT = 5

// Five stars in a row must fit the width of a small round screen.
private val starSize = 30.dp
private val starSpacing = 1.dp

// As large as fits under the stars, where a round screen is already narrowing.
private val actionSize = 40.dp
private val actionIconSize = 28.dp
private val actionPadding = 8.dp

private const val FAVORITE_PULSE_MILLIS = 350

// Bursts from the bottom edge of the face and reaches past the stars.
private val facePopcorn = PopcornBurst(
    count = 26,
    startX = -64F..64F,
    rise = 90F..150F,
)

// The star under the finger grows and rises, staying clear of the label above the row.
private const val ACTIVE_STAR_SCALE_GAIN = 0.2F
private const val ACTIVE_STAR_ANIMATION_MILLIS = 200
private val activeStarLift = 8.dp

private data class ActiveDelight(
    val delight: RatingDelight,
    val starIndex: Int,
    val id: Int,
)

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
    canFavorite: Boolean = false,
    favorite: Boolean = false,
    canReact: Boolean = false,
    reactions: List<MediaReaction> = emptyList(),
    onRateClick: (Int) -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onReactionsClick: () -> Unit = {},
) {
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = LocalReduceMotion.current

    val currentRating by rememberUpdatedState(rating)
    val currentOnRateClick by rememberUpdatedState(onRateClick)

    var dragRating by remember { mutableStateOf<Int?>(null) }
    val displayRating = dragRating ?: rating
    val dragStarIndex = dragRating?.let { (it + 1) / 2 - 1 }

    var activeDelight by remember { mutableStateOf<ActiveDelight?>(null) }
    val commitRating: (Int) -> Unit = { committed ->
        currentOnRateClick(committed)
        activeDelight = ratingDelight(committed)?.let { delight ->
            ActiveDelight(
                delight = delight,
                starIndex = (committed + 1) / 2 - 1,
                id = (activeDelight?.id ?: 0) + 1,
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Equal weights above and below keep the stars on the centre line, whatever surrounds them.
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .weight(1F)
                    .padding(
                        bottom = when {
                            canReact || canFavorite -> 20.dp
                            else -> 12.dp
                        },
                    ),
            ) {
                // A finger on the stars hides everything below it, so the dragged value shows above them.
                Text(
                    text = when {
                        displayRating > 0 -> {
                            val stars = displayRating / 2F
                            val starsText = stars.toString().removeSuffix(".0")
                            "$starsText • ${UserRating.getSlug(stars, resources)}"
                        }
                        dragRating != null -> {
                            stringResource(R.string.text_no_rating)
                        }
                        else -> {
                            stringResource(R.string.text_rate_prompt_1)
                        }
                    },
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = when {
                        displayRating > 0 || dragRating != null -> TraktTheme.colors.textPrimary
                        else -> TraktTheme.colors.textSecondary
                    },
                    maxLines = 1,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(starSpacing, Alignment.CenterHorizontally),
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
                            commitRating(if (currentRating == fullRating) fullRating - 1 else fullRating)
                        },
                        onRate = commitRating,
                    )
                },
            ) {
                repeat(STARS_COUNT) { index ->
                    val fullRating = (index + 1) * 2
                    RatingStar(
                        iconRes = when {
                            displayRating >= fullRating -> R.drawable.ic_star_trakt_on
                            displayRating == fullRating - 1 -> R.drawable.ic_star_trakt_half
                            else -> R.drawable.ic_star_trakt_off
                        },
                        active = index == dragStarIndex,
                    )
                }
            }
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .weight(1F)
                    .padding(top = 12.dp),
            ) {
                if (canFavorite || canReact) {
                    RatingActions(
                        canFavorite = canFavorite,
                        favorite = favorite,
                        canReact = canReact,
                        reactions = reactions,
                        onFavoriteClick = onFavoriteClick,
                        onReactionsClick = onReactionsClick,
                    )
                }
            }
        }

        val delight = activeDelight
        if (delight != null && !reduceMotion) {
            RatingDelightCanvas(
                delight = delight.delight,
                key = delight.id,
                modifier = Modifier.fillMaxSize(),
                popcorn = facePopcorn,
                origin = {
                    if (delight.delight == RatingDelight.Popcorn) {
                        Offset(center.x, size.height)
                    } else {
                        val offset = (delight.starIndex - STARS_COUNT / 2) * (starSize + starSpacing).toPx()
                        Offset(
                            x = center.x + if (layoutDirection == LayoutDirection.Rtl) -offset else offset,
                            y = center.y,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun RatingActions(
    canFavorite: Boolean,
    favorite: Boolean,
    canReact: Boolean,
    reactions: List<MediaReaction>,
    onFavoriteClick: () -> Unit,
    onReactionsClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (canFavorite) {
            FavoriteAction(
                favorite = favorite,
                onClick = onFavoriteClick,
            )
        }
        if (canReact) {
            RatingAction(onClick = onReactionsClick) {
                if (reactions.isEmpty()) {
                    Icon(
                        painter = painterResource(R.drawable.ic_reaction_add),
                        contentDescription = null,
                        tint = TraktTheme.colors.textPrimary,
                        modifier = Modifier.size(actionIconSize),
                    )
                } else {
                    Text(
                        text = reactions.joinToString(separator = "") { it.emoji },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteAction(
    favorite: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()

    val scale = remember { Animatable(1F) }
    var glowId by remember { mutableIntStateOf(0) }

    Box(contentAlignment = Alignment.Center) {
        RatingAction(
            onClick = {
                haptic.performHapticFeedback(
                    if (favorite) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                )
                if (!favorite) {
                    glowId++
                }
                onClick()

                if (!reduceMotion) {
                    scope.launch {
                        scale.animateTo(
                            targetValue = 1F,
                            animationSpec = keyframes {
                                durationMillis = FAVORITE_PULSE_MILLIS
                                1.2F at 100
                                0.9F at 250
                                1F at FAVORITE_PULSE_MILLIS
                            },
                        )
                    }
                }
            },
        ) {
            Icon(
                painter = painterResource(
                    if (favorite) R.drawable.ic_heart_on else R.drawable.ic_heart_off,
                ),
                contentDescription = null,
                tint = if (favorite) Red500 else TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .size(actionIconSize)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
        if (glowId > 0 && !reduceMotion) {
            RatingDelightCanvas(
                delight = RatingDelight.FavoriteGlow,
                key = glowId,
                modifier = Modifier.matchParentSize(),
                origin = { center },
            )
        }
    }
}

@Composable
private fun RatingAction(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = actionSize)
            .height(actionSize)
            .clip(CircleShape)
            .onClick(onClick = onClick)
            .padding(horizontal = actionPadding),
    ) {
        content()
    }
}

@Composable
private fun RatingStar(
    @DrawableRes iconRes: Int,
    active: Boolean,
) {
    val activeFraction by animateFloatAsState(
        targetValue = if (active) 1F else 0F,
        animationSpec = tween(ACTIVE_STAR_ANIMATION_MILLIS),
        label = "activeFraction",
    )

    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = TraktTheme.colors.textPrimary,
        modifier = Modifier
            .size(starSize)
            .graphicsLayer {
                val scale = 1F + ACTIVE_STAR_SCALE_GAIN * activeFraction
                scaleX = scale
                scaleY = scale
                translationY = -activeStarLift.toPx() * activeFraction
            },
    )
}

private suspend fun PointerInputScope.detectRatingGestures(
    isRtl: Boolean,
    onDrag: (Int?) -> Unit,
    onTap: (Int) -> Unit,
    onRate: (Int) -> Unit,
) {
    fun ratingAt(rawX: Float): Int {
        val rowPx = size.width.toFloat()
        val starPx = rowPx / STARS_COUNT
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
        CheckInRatingView(
            rating = 7,
            canFavorite = true,
            favorite = true,
            canReact = true,
            reactions = listOf(MediaReaction.HeartEyes, MediaReaction.MindBlown, MediaReaction.Rofl),
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewUnrated() {
    TraktTheme {
        CheckInRatingView(
            rating = 0,
            canFavorite = true,
            canReact = true,
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewEpisode() {
    TraktTheme {
        CheckInRatingView(rating = 8)
    }
}
