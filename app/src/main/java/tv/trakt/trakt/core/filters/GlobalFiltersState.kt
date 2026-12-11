package tv.trakt.trakt.core.filters

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import tv.trakt.trakt.common.core.streamings.model.StreamingServiceOptions
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode

@Immutable
internal data class GlobalFiltersState(
    val mode: GlobalFilterMode? = null,
    val filter: GlobalFilter = GlobalFilter.Default,
    val parentalGuideExpanded: Boolean = true,
    val ratingsExpanded: Boolean = false,
    val likedGenres: ImmutableList<MediaGenre>? = null,
    val streamingOptions: StreamingServiceOptions = StreamingServiceOptions(),
)
