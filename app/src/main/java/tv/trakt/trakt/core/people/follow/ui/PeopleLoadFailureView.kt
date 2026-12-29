package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun PeopleLoadFailureView(
    message: String,
    modifier: Modifier = Modifier,
    onRetryClick: () -> Unit = {},
) {
    Column(
        verticalArrangement = spacedBy(12.dp),
        modifier = modifier,
    ) {
        Text(
            text = message,
            style = TraktTheme.typography.paragraphSmaller,
            color = TraktTheme.colors.textSecondary,
        )
        OutlinePillButton(
            text = stringResource(R.string.button_text_retry),
            onClick = onRetryClick,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        PeopleLoadFailureView(
            message = stringResource(R.string.list_placeholder_cast_crew_failed),
        )
    }
}
