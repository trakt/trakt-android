package tv.trakt.trakt.core.summary.lore.model

import androidx.compose.runtime.Immutable
import tv.trakt.trakt.common.model.Movie as MovieModel
import tv.trakt.trakt.common.model.Show as ShowModel

@Immutable
internal sealed interface LoreMenuMedia {
    data class Movie(
        val movie: MovieModel,
    ) : LoreMenuMedia

    data class Show(
        val show: ShowModel,
    ) : LoreMenuMedia
}
