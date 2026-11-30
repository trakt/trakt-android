package tv.trakt.trakt.common.model

import androidx.compose.runtime.Immutable
import org.openapitools.client.models.GetUsersYearInReview200Response
import kotlin.math.roundToInt

@Immutable
data class YearReviewStats(
    val plays: Int,
    val hours: Int,
    val ratings: Int,
    val library: Int,
    val comments: Int,
    val lists: Int,
) {
    companion object {
        fun fromDto(dto: GetUsersYearInReview200Response): YearReviewStats {
            val all = dto.stats.all
            return YearReviewStats(
                plays = all.playCounts.total.toInt(),
                hours = (all.minutes.total.toDouble() / 60).roundToInt(),
                ratings = all.ratingsCounts.total.toInt(),
                library = all.collectedCounts.total.toInt(),
                comments = all.commentsCounts.total.toInt(),
                lists = all.listsCounts.total.toInt(),
            )
        }
    }
}
