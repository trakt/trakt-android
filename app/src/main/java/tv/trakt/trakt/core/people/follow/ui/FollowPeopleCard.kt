package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Images.Size.Thumb
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.VerticalImageAspectRatio

private const val FACE_COUNT = 3
private val FaceSize = 40.dp
private val FaceOverlap = 18.dp
private val CardCorner = RoundedCornerShape(15.dp)

/**
 * Opens Cast & crew. Null [people] means they are still loading.
 */
@Composable
internal fun FollowPeopleCard(
    people: ImmutableList<Person>?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(6.dp, Alignment.CenterVertically),
        modifier = modifier
            .width(TraktTheme.size.verticalMediaCardSize)
            .aspectRatio(VerticalImageAspectRatio)
            .clip(CardCorner)
            .border(1.dp, TraktTheme.colors.textPrimary.copy(alpha = OUTLINE_ALPHA), CardCorner)
            .onClick(indication = true, onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(bottom = 4.dp)
                .height(FaceSize),
        ) {
            if (people?.isEmpty() == true) {
                Icon(
                    painter = painterResource(R.drawable.ic_person_add),
                    contentDescription = null,
                    tint = TraktTheme.colors.textPrimary,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Faces(people = people.orEmpty().take(FACE_COUNT))
            }
        }

        Text(
            text = stringResource(R.string.text_follow_people_card_title),
            style = TraktTheme.typography.cardTitle,
            color = TraktTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.text_follow_people_card_hint),
            style = TraktTheme.typography.cardSubtitle,
            color = TraktTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Faces(people: List<Person>) {
    Row(horizontalArrangement = spacedBy(-FaceOverlap)) {
        people.forEach { person ->
            AsyncImage(
                model = person.images?.getHeadshotUrl(Thumb),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .size(FaceSize)
                    .border(2.dp, TraktTheme.colors.backgroundPrimary, CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(TraktTheme.colors.placeholderContainer),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        FollowPeopleCard(people = persistentListOf(PreviewData.person1, PreviewData.person2))
    }
}

@PreviewTraktLightDark
@Composable
private fun NoFacesPreview() {
    TraktThemePreview {
        FollowPeopleCard(people = persistentListOf())
    }
}
