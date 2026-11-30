package tv.trakt.trakt.core.profile.sections.yir.model

import androidx.compose.runtime.Immutable

@Immutable
internal sealed interface ProfileYearInReview {
    data class Review(
        val url: String,
    ) : ProfileYearInReview

    data object Upsell : ProfileYearInReview
}
