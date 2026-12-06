package tv.trakt.trakt.core.filters.views

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.core.filters.GlobalFiltersState
import tv.trakt.trakt.core.filters.views.dropdowns.DropdownOption
import tv.trakt.trakt.resources.R

internal sealed interface GenreChoice {
    data object Favorites : GenreChoice

    data class Genre(
        val genre: MediaGenre,
    ) : GenreChoice
}

@Composable
internal fun GenreChoice.toDropdownOption(): DropdownOption<GenreChoice?> {
    return DropdownOption(
        raw = this,
        displayString = when (this) {
            GenreChoice.Favorites -> stringResource(R.string.option_text_my_favorites)
            is GenreChoice.Genre -> stringResource(genre.displayStringRes)
        },
    )
}

@Composable
internal fun genreChoiceOptions(state: GlobalFiltersState): ImmutableList<DropdownOption<GenreChoice?>> {
    return buildList<DropdownOption<GenreChoice?>> {
        add(DropdownOption(null, stringResource(R.string.option_text_all)))
        if (!state.likedGenres.isNullOrEmpty()) {
            add(GenreChoice.Favorites.toDropdownOption())
        }
        addAll(MediaGenre.entries.map { GenreChoice.Genre(it).toDropdownOption() })
    }.toImmutableList()
}

internal fun GlobalFilter.includedGenreChoices(): List<GenreChoice> {
    return listOfNotNull(GenreChoice.Favorites.takeIf { favoriteGenres?.excluded == false }) +
        genre.orEmpty().map(GenreChoice::Genre)
}

internal fun GlobalFilter.excludedGenreChoices(): List<GenreChoice> {
    return listOfNotNull(GenreChoice.Favorites.takeIf { favoriteGenres?.excluded == true }) +
        excludedGenres.orEmpty().map(GenreChoice::Genre)
}

internal fun GlobalFilter.withGenreChoices(
    included: List<GenreChoice?>,
    excluded: List<GenreChoice?>,
    likedGenres: List<MediaGenre>?,
): GlobalFilter {
    val favorites = likedGenres.orEmpty().toImmutableList()
    return copy(
        genre = included.toGenres(),
        excludedGenres = excluded.toGenres(),
        favoriteGenres = when (GenreChoice.Favorites) {
            in included -> GlobalFilter.FavoriteGenres(favorites, excluded = false)
            in excluded -> GlobalFilter.FavoriteGenres(favorites, excluded = true)
            else -> null
        },
    )
}

private fun List<GenreChoice?>.toGenres(): ImmutableList<MediaGenre>? {
    return filterIsInstance<GenreChoice.Genre>()
        .map { it.genre }
        .takeIf { it.isNotEmpty() }
        ?.toImmutableList()
}
