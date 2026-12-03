package tv.trakt.trakt.ui.components.backdropimage

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Tracks how far the content of a lazy list or grid has moved from its top. Nested scroll deltas
 * miss clamps after the content shrinks, so this follows the laid out item positions instead.
 */
internal class LazyContentOffset(
    private var offset: Float?,
) {
    private var positions: Map<Any, Int> = emptyMap()

    /**
     * Returns the offset in pixels, or null when it is unknown: the first item is off screen and
     * no item stayed visible since the last layout, as after a jump or a content swap.
     */
    fun update(
        items: List<Pair<Any, Int>>,
        firstItemPosition: Int?,
    ): Float? {
        if (items.isEmpty()) {
            // Also empty before the first measure after a restore, so keep the saved offset.
            return offset ?: 0F
        }

        val current = items.toMap()
        offset = when {
            firstItemPosition != null -> (-firstItemPosition).coerceAtLeast(0).toFloat()
            positions.isEmpty() -> offset
            else -> anchorDelta(current)?.let { delta -> offset?.plus(delta) }
        }
        positions = current
        return offset
    }

    private fun anchorDelta(current: Map<Any, Int>): Float? {
        val anchor = current.keys.firstOrNull { it in positions } ?: return null
        return (positions.getValue(anchor) - current.getValue(anchor)).toFloat()
    }

    companion object {
        val Saver = Saver<LazyContentOffset, Float>(
            save = { it.offset },
            restore = { LazyContentOffset(it) },
        )
    }
}

/**
 * Reads the content offset. Call it inside a draw or graphics layer block so the caller redraws
 * on every layout without recomposing.
 */
@Composable
internal fun rememberContentOffset(state: LazyListState): () -> Float? {
    val tracker = rememberSaveable(saver = LazyContentOffset.Saver) { LazyContentOffset(null) }
    return remember(state, tracker) {
        {
            val items = state.layoutInfo.visibleItemsInfo
            tracker.update(
                items = items.map { it.key to it.offset },
                firstItemPosition = items.firstOrNull { it.index == 0 }?.offset,
            )
        }
    }
}

@Composable
internal fun rememberContentOffset(state: LazyGridState): () -> Float? {
    val tracker = rememberSaveable(saver = LazyContentOffset.Saver) { LazyContentOffset(null) }
    return remember(state, tracker) {
        {
            val items = state.layoutInfo.visibleItemsInfo
            tracker.update(
                items = items.map { it.key to it.offset.y },
                firstItemPosition = items.firstOrNull { it.index == 0 }?.offset?.y,
            )
        }
    }
}

/**
 * Moves the element up by [ratio] of the content offset and hides it while the offset is unknown.
 */
internal fun Modifier.parallax(
    contentOffset: () -> Float?,
    ratio: Float,
): Modifier {
    return graphicsLayer {
        val offset = contentOffset()
        if (offset == null) {
            alpha = 0F
        } else {
            translationY = -ratio * offset
        }
    }
}
