package tv.trakt.trakt.core.shows.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.onClickCombined
import tv.trakt.trakt.common.helpers.extensions.relativeDateTimeString
import tv.trakt.trakt.common.helpers.extensions.rememberDurationFormat
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import java.time.temporal.ChronoUnit.DAYS
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private const val SEPARATOR = "  •  "

@Composable
fun ShowMetaFooter(
    show: Show,
    modifier: Modifier = Modifier,
    secondary: Boolean = false,
    loading: Boolean = false,
    rating: Boolean = true,
    episodes: Int = show.airedEpisodes,
    userRating: UserRating? = null,
    duration: Duration? = null,
    check: Boolean = false,
    mediaIcon: Boolean = false,
    textStyle: TextStyle = TraktTheme.typography.cardSubtitle.copy(
        fontWeight = W500,
    ),
    onCheckClick: (() -> Unit)? = null,
    onCheckLongClick: (() -> Unit)? = null,
) {
    val epsString = stringResource(R.string.tag_text_number_of_episodes, episodes)
    val metaString = remember(show, episodes, epsString) {
        buildString {
            show.releasedAt?.let {
                append(it.toLocal().year)
            }
            if (episodes > 0) {
                if (isNotEmpty()) append(SEPARATOR)
                append(epsString)
            }
            if (!show.certification.isNullOrBlank()) {
                if (isNotEmpty()) append(SEPARATOR)
                append(show.certification)
            }
        }
    }

    val isReleased = show.rememberReleased()

    Row(
        horizontalArrangement = SpaceBetween,
        verticalAlignment = when {
            check -> Alignment.Bottom
            else -> Alignment.CenterVertically
        },
        modifier = modifier
            .fillMaxWidth(),
    ) {
        val textColor = when {
            secondary -> TraktTheme.colors.textSecondary
            else -> TraktTheme.colors.textPrimary
        }

        if (isReleased) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (mediaIcon) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shows_off),
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer {
                                translationY = -0.66.dp.toPx()
                            },
                    )
                }
                Text(
                    text = metaString,
                    color = textColor,
                    style = textStyle,
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar_upcoming),
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = show.releasedAt?.toLocal()?.relativeDateTimeString() ?: "TBA",
                    color = textColor,
                    style = textStyle,
                )
            }
        }

        if (rating && !secondary && isReleased && !check) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(2.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_star_trakt_on),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = when {
                        show.rating.rating > 0 -> TraktTheme.colors.accentPalette.shade400
                        else -> TraktTheme.colors.textSecondary
                    },
                )
                Text(
                    text = if (show.rating.rating > 0) "${show.rating.ratingPercent}%" else "-",
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.meta.copy(fontSize = 12.sp),
                )
            }
        }

        if (userRating != null && userRating.rating > 0 && !check) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(2.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_star_trakt_on),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = TraktTheme.colors.textPrimary,
                )
                Text(
                    text = userRating.rating5Scale,
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.meta.copy(fontSize = 13.sp),
                )
            }
        }

        if (duration != null && duration.isPositive() && !check) {
            val durationText = rememberDurationFormat(duration.inWholeMinutes)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(2.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_clock),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = TraktTheme.colors.textPrimary,
                )
                Text(
                    text = durationText,
                    color = TraktTheme.colors.textPrimary,
                    style = TraktTheme.typography.meta.copy(fontSize = 12.sp),
                )
            }
        }

        if (check && !secondary) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp),
            ) {
                if (loading) {
                    FilmProgressIndicator(
                        size = 16.dp,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_2),
                        contentDescription = null,
                        tint = TraktTheme.colors.textPrimary,
                        modifier = Modifier
                            .size(20.dp)
                            .onClickCombined(
                                onClick = onCheckClick,
                                onLongClick = onCheckLongClick,
                            ),
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 300, locale = "us")
@Composable
private fun Preview() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1,
        )
    }
}

@Preview(widthDp = 300, locale = "us")
@Composable
private fun Preview2() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1.copy(
                releasedAt = nowUtcInstant().minus(3, DAYS),
            ),
            rating = false,
        )
    }
}

@Preview(widthDp = 300, locale = "us")
@Composable
private fun Preview3() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1.copy(
                releasedAt = nowUtcInstant().minus(3, DAYS),
            ),
            rating = false,
            check = true,
        )
    }
}

@Preview(widthDp = 300, locale = "us")
@Composable
private fun Preview4() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1.copy(
                releasedAt = nowUtcInstant().minus(3, DAYS),
            ),
            rating = true,
            check = true,
            loading = true,
            mediaIcon = true,
        )
    }
}

@Preview(widthDp = 300, locale = "us")
@Composable
private fun Preview5() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1.copy(
                releasedAt = nowUtcInstant().minus(3, DAYS),
            ),
            rating = false,
            check = true,
            loading = true,
            mediaIcon = true,
            secondary = true,
        )
    }
}

private val PreviewShowUserRating = UserRating(
    mediaId = PreviewData.show1.ids.trakt,
    mediaType = MediaType.Show,
    rating = 7,
)

@Preview(widthDp = 300, locale = "us")
@Composable
private fun PreviewUserRating() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1,
            userRating = PreviewShowUserRating,
        )
    }
}

@Preview(widthDp = 300, locale = "us")
@Composable
private fun PreviewUserRatingOnly() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1,
            rating = false,
            userRating = PreviewShowUserRating,
            mediaIcon = true,
        )
    }
}

@Preview(widthDp = 300, locale = "us")
@Composable
private fun PreviewUserRatingDuration() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1,
            rating = false,
            userRating = PreviewShowUserRating,
            duration = 45.minutes,
        )
    }
}

@Preview(widthDp = 300, locale = "ar")
@Composable
private fun PreviewRtl() {
    TraktTheme {
        ShowMetaFooter(
            show = PreviewData.show1,
            rating = true,
            check = true,
            mediaIcon = true,
        )
    }
}
