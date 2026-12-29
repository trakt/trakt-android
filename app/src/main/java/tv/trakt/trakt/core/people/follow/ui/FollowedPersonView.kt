package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.dayMonthFormat
import tv.trakt.trakt.common.helpers.extensions.nowLocalDay
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Images.Size.Thumb
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.core.people.follow.model.FollowedPersonItem
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import java.time.LocalDate

internal val FollowedPersonWidth = 72.dp
internal val FollowedPersonPhotoSize = 64.dp

@Composable
internal fun FollowedPersonView(
    item: FollowedPersonItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(6.dp),
        modifier = modifier
            .width(FollowedPersonWidth)
            .onClick(onClick = onClick),
    ) {
        AsyncImage(
            model = item.person.images?.getHeadshotUrl(Thumb),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .size(FollowedPersonPhotoSize)
                .border(2.dp, TraktTheme.colors.accent, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(TraktTheme.colors.placeholderContainer),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy(1.dp),
        ) {
            Text(
                text = item.person.name,
                style = TraktTheme.typography.cardTitle,
                color = TraktTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when (val title = item.nextTitle) {
                    null -> item.person.roleName()
                    else -> releaseDateText(title.releaseDate)
                },
                style = TraktTheme.typography.cardSubtitle,
                color = TraktTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun releaseDateText(date: LocalDate?): String {
    return when {
        date == null -> stringResource(R.string.text_person_no_date_yet)
        date.isBefore(nowLocalDay().plusYears(1)) -> date.format(dayMonthFormat())
        else -> date.year.toString()
    }
}

internal fun List<Person>.namesLabel(): String {
    val first = firstOrNull()?.name.orEmpty()
    return when {
        size > 1 -> "$first +${size - 1}"
        else -> first
    }
}

internal fun Person.roleName(): String {
    return knownForDepartment
        ?.replaceFirstChar { it.uppercaseChar() }
        .orEmpty()
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        FollowedPersonView(
            item = FollowedPersonItem(person = PreviewData.person1, nextTitle = null),
        )
    }
}
