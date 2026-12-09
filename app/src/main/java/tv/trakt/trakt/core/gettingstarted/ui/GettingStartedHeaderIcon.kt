package tv.trakt.trakt.core.gettingstarted.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import tv.trakt.trakt.common.helpers.extensions.onClick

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
) {
    GettingStartedRing(
        done = header.done,
        total = header.total,
        skipped = header.skipped,
        modifier = modifier.onClick(onClick = header.onClick),
    )
}
