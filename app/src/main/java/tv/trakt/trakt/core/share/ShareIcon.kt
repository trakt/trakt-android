package tv.trakt.trakt.core.share

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import tv.trakt.trakt.common.analytics.experiments.ExperimentVariant
import tv.trakt.trakt.resources.R

val LocalShareIconVariant = compositionLocalOf<ExperimentVariant?> { null }

@DrawableRes
@Composable
@ReadOnlyComposable
internal fun shareIconRes(): Int {
    return when (LocalShareIconVariant.current) {
        ExperimentVariant.Test -> R.drawable.ic_share_arrow
        ExperimentVariant.Control, null -> R.drawable.ic_share
    }
}
