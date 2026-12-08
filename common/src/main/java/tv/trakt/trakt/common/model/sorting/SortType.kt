package tv.trakt.trakt.common.model.sorting

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.resources.R

enum class SortType(
    @param:StringRes override val displayStringRes: Int,
    @param:DrawableRes override val displayIconRes: Int?,
    override val value: String,
) : SortOption {
    Rank(R.string.button_text_sort_rank, R.drawable.ic_format_bullet_list, "rank"),
    Added(R.string.button_text_sort_added_date, R.drawable.ic_calendar_check, "added"),
    Runtime(R.string.button_text_sort_runtime, R.drawable.ic_clock, "runtime"),
    Rating(R.string.button_text_sort_rating, R.drawable.ic_star, "percentage"),
    UserRating(R.string.button_text_sort_my_rating, R.drawable.ic_star, "my_rating"),
    Released(R.string.button_text_sort_release_date, R.drawable.ic_calendar, "released"),
    Title(R.string.button_text_sort_title, R.drawable.ic_az, "title"),
    ForYou(R.string.button_text_sort_for_you, R.drawable.ic_fingerprint, "for_you"),
    ;

    override val orderable: Boolean
        get() = this != ForYou

    override fun descriptionRes(order: SortOrder): Int? {
        return when (this) {
            ForYou -> R.string.button_description_sort_for_you
            Rank, Added, Runtime, Rating, UserRating, Released, Title -> null
        }
    }

    companion object {
        val Standard: ImmutableList<SortType> = entries
            .filter { it != ForYou }
            .toImmutableList()
    }
}
