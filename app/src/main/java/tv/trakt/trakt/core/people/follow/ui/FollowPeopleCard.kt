package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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

private const val FACE_COUNT = 4
private val FaceSize = 40.dp
private val FaceOverlap = 8.dp
private val CardWidth = 72.dp
private val CardCorner = RoundedCornerShape(15.dp)

/**
 * Opens Cast & crew, with the faces of [followed], or of [suggested] when nobody is followed.
 * Null means they are still loading.
 */
@Composable
internal fun FollowPeopleCard(
    followed: ImmutableList<Person>?,
    suggested: ImmutableList<Person>?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val people = if (followed.isNullOrEmpty()) suggested.takeIf { followed != null } else followed
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(-FaceOverlap, Alignment.CenterVertically),
        modifier = modifier
            .width(CardWidth)
            .height(TraktTheme.size.verticalMediaCardSize / VerticalImageAspectRatio)
            .clip(CardCorner)
            .border(1.dp, TraktTheme.colors.textPrimary.copy(alpha = OUTLINE_ALPHA), CardCorner)
            .onClick(indication = true, onClick = onClick),
    ) {
        if (people == null) {
            return@Column
        }
        people.take(FACE_COUNT).forEach { Face(it) }
        AddCircle()
    }
}

@Composable
private fun Face(person: Person) {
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

@Composable
private fun AddCircle() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(FaceSize)
            .background(TraktTheme.colors.backgroundPrimary, CircleShape)
            .padding(2.dp)
            .border(1.5.dp, TraktTheme.colors.textSecondary, CircleShape),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun FollowingPreview() {
    TraktThemePreview {
        FollowPeopleCard(
            followed = persistentListOf(PreviewData.person1, PreviewData.person2),
            suggested = null,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun NobodyFollowedPreview() {
    TraktThemePreview {
        FollowPeopleCard(
            followed = persistentListOf(),
            suggested = persistentListOf(PreviewData.person1, PreviewData.person2),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun NoFacesPreview() {
    TraktThemePreview {
        FollowPeopleCard(
            followed = persistentListOf(),
            suggested = persistentListOf(),
        )
    }
}
