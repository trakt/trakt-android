package tv.trakt.trakt.core.people.follow.ui.context

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.core.people.follow.ui.roleName
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.GhostButton
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun PersonContextView(
    person: Person,
    actionText: String,
    @DrawableRes actionIconRes: Int,
    modifier: Modifier = Modifier,
    onActionClick: () -> Unit = {},
) {
    Column(modifier = modifier) {
        Column(
            verticalArrangement = spacedBy(2.dp),
        ) {
            Text(
                text = person.name,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.heading3,
                maxLines = 1,
                overflow = Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = TraktTheme.typography.heading3.fontSize,
                    minFontSize = 20.sp,
                    stepSize = 2.sp,
                ),
            )
            Text(
                text = person.roleName(),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
            )
        }

        Spacer(
            modifier = Modifier
                .padding(top = 22.dp)
                .background(TraktTheme.colors.separator)
                .fillMaxWidth()
                .height(1.dp),
        )

        GhostButton(
            text = actionText,
            onClick = onActionClick,
            iconSize = 22.dp,
            iconSpace = 16.dp,
            icon = painterResource(actionIconRes),
            modifier = Modifier
                .padding(top = 14.dp)
                .graphicsLayer {
                    translationX = -6.dp.toPx()
                },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        PersonContextView(
            person = PreviewData.person1,
            actionText = stringResource(R.string.button_text_unfollow),
            actionIconRes = R.drawable.ic_person_remove,
        )
    }
}
