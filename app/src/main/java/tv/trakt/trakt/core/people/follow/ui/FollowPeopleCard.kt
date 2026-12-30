package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
private val CardWidth = 60.dp
private val FaceSize = 40.dp
private val FaceOverlap = 10.dp
private val FaceBorder = 1.5.dp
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
    val facesAlpha by animateFloatAsState(
        targetValue = if (people == null) 0F else 1F,
        label = "facesAlpha",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(-FaceOverlap, Alignment.CenterVertically),
        modifier = modifier
            .width(CardWidth)
            .height(TraktTheme.size.verticalMediaCardSize / VerticalImageAspectRatio)
            .clip(CardCorner)
            .border(1.dp, TraktTheme.colors.textPrimary.copy(alpha = OUTLINE_ALPHA), CardCorner)
            .onClick(indication = true, onClick = onClick)
            .graphicsLayer { alpha = facesAlpha },
    ) {
        people.orEmpty().take(FACE_COUNT).forEach { person ->
            Face(person = person)
        }
        AddIcon()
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
            .background(TraktTheme.colors.backgroundPrimary, CircleShape)
            .padding(FaceBorder)
            .clip(CircleShape)
            .background(TraktTheme.colors.placeholderContainer),
    )
}

@Composable
private fun AddIcon() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(FaceSize)
            .background(TraktTheme.colors.backgroundPrimary, CircleShape)
            .padding(FaceBorder)
            .border(FaceBorder, TraktTheme.colors.textPrimary.copy(alpha = OUTLINE_ALPHA), CircleShape),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(16.dp),
        )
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
