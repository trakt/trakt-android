package tv.trakt.trakt.core.mixtape

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.mixtape.MixtapeItem
import tv.trakt.trakt.core.mixtape.model.MixtapePicker

internal const val MAX_MIXTAPE_PICKS = 5

@Immutable
internal data class MixtapeState(
    val type: MediaType = MediaType.Show,
    val picks: ImmutableList<MixtapeItem> = persistentListOf(),
    val picker: MixtapePicker = MixtapePicker(),
    val loading: Boolean = true,
    val settling: Boolean = false,
    val error: Boolean = false,
    val mixing: Boolean = false,
) {
    val isFull: Boolean
        get() = picks.size >= MAX_MIXTAPE_PICKS

    val isOutOfFits: Boolean
        get() = (picker.kind == MixtapePicker.Kind.Closest || hasEmptyFits) &&
            !loading &&
            !settling &&
            !isFull &&
            !error

    private val hasEmptyFits: Boolean
        get() = picker.kind == MixtapePicker.Kind.Fits && picker.items.isEmpty()
}
